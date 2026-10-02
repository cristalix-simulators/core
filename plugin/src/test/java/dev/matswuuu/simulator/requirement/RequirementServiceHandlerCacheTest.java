package dev.matswuuu.simulator.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the memoisation {@link RequirementService#findHandler} performs.
 *
 * <p>That cache exists because {@code getRequirementData} calls {@code findHandler} four times, each call
 * streaming every registered handler, and each {@code supports} reaching
 * {@code GenericUtils.getTypeArguments(clazz) -> clazz.getGenericInterfaces()}, which allocates a fresh
 * {@code Type[]} on every invocation. Putting the quest HUD's snapshot on the shared 20-tick poll turned
 * that from one quest per player on demand into every requirement of every quest per player per second,
 * on the main thread. The quest menu, which resolves handlers for one quest at a time when a player opens
 * it, pays the same cost and benefits from the same cache.
 *
 * <p>The stubs below are hand-rolled rather than mocked, matching {@code AbstractRequirementHandlerTest} and
 * {@code RecordingDelegate}: this repo has no mocking library and this change does not add one. Each stub
 * names its context type directly instead of extending a shared generic base, for the reason
 * {@code RecordingDelegate} documents — {@code GenericUtils.getTypeArguments} resolves the context type
 * through the first parameterized interface of the runtime class, and a generic base would erase it down
 * to a type variable.
 */
class RequirementServiceHandlerCacheTest {

    static class ContextA implements RequirementContext {
        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }
    }

    static class ContextB implements RequirementContext {
        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }
    }

    /**
     * Counts how often {@code findHandler} streamed it — that is what the cache exists to stop — and can
     * be switched off to stand in for "the registered handler set no longer resolves this key".
     */
    static class GoToPointHandler implements RequirementHandler<ContextA, GoToPointRequirement> {

        private int supportsCalls;
        private boolean matching = true;

        @Override
        public boolean supports(RequirementContext context, Requirement requirement) {
            supportsCalls++;
            return matching && RequirementHandler.super.supports(context, requirement);
        }

        void stopMatching() {
            this.matching = false;
        }

        int supportsCalls() {
            return supportsCalls;
        }

        @Override
        public BigNumber getRequired(GoToPointRequirement requirement) {
            return new BigNumber(1);
        }

        @Override
        public BigNumber getCompleted(ContextA context, GoToPointRequirement requirement) {
            return BigNumber.ZERO;
        }
    }

    static class ContextBHandler implements RequirementHandler<ContextB, GoToPointRequirement> {

        @Override
        public BigNumber getRequired(GoToPointRequirement requirement) {
            return new BigNumber(1);
        }

        @Override
        public BigNumber getCompleted(ContextB context, GoToPointRequirement requirement) {
            return BigNumber.ZERO;
        }
    }

    static class AwakeObjectHandler implements RequirementHandler<ContextA, AwakeObjectRequirement> {

        @Override
        public BigNumber getRequired(AwakeObjectRequirement requirement) {
            return new BigNumber(1);
        }

        @Override
        public BigNumber getCompleted(ContextA context, AwakeObjectRequirement requirement) {
            return BigNumber.ZERO;
        }
    }

    @Test
    void secondLookupIsServedFromTheCache() {
        GoToPointHandler handler = new GoToPointHandler();
        GoToPointRequirement requirement = new GoToPointRequirement();

        RequirementService cached = new RequirementService();
        cached.registerHandler(handler);
        RequirementHandler<ContextA, GoToPointRequirement> first = cached.findHandler(new ContextA(), requirement);
        int callsAfterFirst = handler.supportsCalls();

        RequirementHandler<ContextA, GoToPointRequirement> second = cached.findHandler(new ContextA(), requirement);

        assertSame(first, second, "a cache hit must return the same handler, not a re-resolved one");
        assertEquals(callsAfterFirst, handler.supportsCalls(),
                "a cache hit must not stream the handlers again");

        // The memoised answer is the one the uncached lookup produces, not a different winner.
        RequirementService uncached = new RequirementService();
        uncached.registerHandler(handler);
        assertSame(first, uncached.findHandler(new ContextA(), requirement));
    }

    @Test
    void registerHandlerReplacesAnAlreadyCachedHandler() {
        GoToPointHandler original = new GoToPointHandler();
        RequirementService service = new RequirementService();
        service.registerHandler(original);
        assertSame(original, service.findHandler(new ContextA(), new GoToPointRequirement()));

        // Switch the cached handler off before registering the replacement. `handlers` is a HashSet, so
        // without this the winner of the re-resolved key would be unspecified and the assertion could not
        // be about staleness. With it, `original` cannot win and `replacement` is the only candidate.
        original.stopMatching();
        GoToPointHandler replacement = new GoToPointHandler();
        service.registerHandler(replacement);

        assertSame(replacement, service.findHandler(new ContextA(), new GoToPointRequirement()),
                "registerHandler must invalidate the cache; a stale entry would keep serving the old handler");
    }

    @Test
    void aMissingHandlerThrowsAndIsNotCachedAsAbsent() {
        RequirementService service = new RequirementService();
        service.registerHandler(new GoToPointHandler());

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> service.findHandler(new ContextB(), new GoToPointRequirement()));
        assertTrue(thrown.getMessage().contains("ContextB"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("GoToPointRequirement"), thrown.getMessage());

        // Repeated lookups keep throwing rather than being memoised as a miss.
        assertThrows(IllegalStateException.class,
                () -> service.findHandler(new ContextB(), new GoToPointRequirement()));

        // And the miss is not sticky: registering the missing handler resolves the same key afterwards.
        // This is the shape `SimulatorModule` relies on, where handlers are registered after the HUD poll
        // has already been scheduled.
        ContextBHandler forB = new ContextBHandler();
        service.registerHandler(forB);
        assertSame(forB, service.findHandler(new ContextB(), new GoToPointRequirement()));
    }

    @Test
    void keysIncludeTheRequirementTypeAsWellAsTheContext() {
        GoToPointHandler forGoToPoint = new GoToPointHandler();
        AwakeObjectHandler forAwakeObject = new AwakeObjectHandler();
        RequirementService service = new RequirementService();
        service.registerHandler(forGoToPoint);
        service.registerHandler(forAwakeObject);

        // Same context, two requirement types. A key built from the context class alone would hand the
        // second lookup the first's handler.
        assertSame(forGoToPoint, service.findHandler(new ContextA(), new GoToPointRequirement()));
        assertSame(forAwakeObject, service.findHandler(new ContextA(), new AwakeObjectRequirement()));
        assertSame(forGoToPoint, service.findHandler(new ContextA(), new GoToPointRequirement()));
    }

    @Test
    void keysIncludeTheContextAsWellAsTheRequirementType() {
        GoToPointHandler forContextA = new GoToPointHandler();
        ContextBHandler forContextB = new ContextBHandler();
        RequirementService service = new RequirementService();
        service.registerHandler(forContextA);
        service.registerHandler(forContextB);

        // The mirror of keysIncludeTheRequirementTypeAsWellAsTheContext: same requirement type, two contexts.
        // A key built from the requirement class alone passes that test and this one fails, because
        // AbstractRequirementHandler#supports also consults its delegates, which differ per context. The
        // symptom of dropping the context half is not a crash but a quest's requirement being resolved
        // through the guide's handler - the exact confusion the key exists to prevent, so it cannot be
        // caught by assertSame alone; each context has to be asked while the other's entry is cached.
        GoToPointRequirement requirement = new GoToPointRequirement();
        assertSame(forContextA, service.findHandler(new ContextA(), requirement));
        assertSame(forContextB, service.findHandler(new ContextB(), requirement));
        assertSame(forContextA, service.findHandler(new ContextA(), requirement));
        assertSame(forContextB, service.findHandler(new ContextB(), requirement));
    }

    @Test
    void aNullArgumentIsReportedInTheFailureMessageRatherThanAsAnNpe() {
        // The miss message reads context.getClass() and requirement.getClass() to say which pair failed, so a
        // null argument has to render as "null" there: reading the class instead trades the
        // IllegalStateException this reports for a NullPointerException thrown from the failure path itself.
        //
        // Both lookups are misses, which takes two arrangements. GenericUtils.match skips null arguments, so
        // a null context matches every handler and a null requirement matches every handler of that context -
        // neither reaches the throw on its own, and a null/null lookup matches everything and returns.
        RequirementService nullContext = new RequirementService();
        nullContext.registerHandler(new GoToPointHandler());
        // GoToPointHandler declares ContextA, so only the requirement rules it out here.
        IllegalStateException missingContext = assertThrows(IllegalStateException.class,
                () -> nullContext.findHandler(null, new AwakeObjectRequirement()));
        assertTrue(missingContext.getMessage().contains("null and "), missingContext.getMessage());
        assertTrue(missingContext.getMessage().contains("AwakeObjectRequirement"), missingContext.getMessage());

        RequirementService nullRequirement = new RequirementService();
        nullRequirement.registerHandler(new ContextBHandler());
        // ContextBHandler declares ContextB, so only the context rules it out here.
        IllegalStateException missingRequirement = assertThrows(IllegalStateException.class,
                () -> nullRequirement.findHandler(new ContextA(), null));
        assertTrue(missingRequirement.getMessage().contains("ContextA and null"),
                missingRequirement.getMessage());
    }
}
