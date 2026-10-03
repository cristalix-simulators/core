package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementCompletedListener;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the completion bracket {@code AbstractRequirementListener#onCompleted} takes around every
 * credit: the requirement's completion state is read before the delegate writes progress and again
 * after, so the moment it crosses to complete is known even though nothing consumes it yet.
 *
 * <p>The reaction to that crossing is an empty block on purpose, so the crossing itself is not
 * observable. What is observable, and what these tests hold, is that both reads happen, that they
 * happen around the write rather than after it, and that crediting itself is unchanged.
 */
class AbstractRequirementListenerTest {

    private static final String COUNT_KEY = "count";
    private static final String MATCHING_ID = "gather-honey";
    private static final String OTHER_ID = "hive-frames";
    private static final BigNumber REQUIRED = new BigNumber(3);

    /**
     * The progress the delegate writes and the handler reads are the same map, so the second
     * completion read sees the write the credit made. A handler answering from a captured constant
     * would make both reads agree with each other and hide a bracket that never looked again.
     */
    private final Map<String, BigNumber> progress = new HashMap<>();
    private final CompletionSpy handler = new CompletionSpy(progress);

    private RequirementService requirementService;
    private RecordingListener listener;
    private RecordingCompletedListener completed;
    private PlayerRequirementContext context;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        requirementService.registerHandler(handler);
        listener = new RecordingListener(requirementService);
        requirementService.registerListener(listener);
        completed = new RecordingCompletedListener();
        requirementService.registerCompletedListener(completed);
        // Nothing on this path calls getSimulatorPlayer(), so no player has to be stood up. A real
        // one would need the SimulatorPlayer subclass the plugin build excludes from test discovery.
        context = new PlayerRequirementContext(null);
    }

    private void offer(Requirement... requirements) {
        listener.addDelegate(new ProgressDelegate(progress, List.of(requirements)));
    }

    private RequirementListener.Context counting(int count) {
        return new RequirementListener.Context(Map.of(COUNT_KEY, new BigNumber(count)));
    }

    private RequirementListener.Context withoutCount() {
        return new RequirementListener.Context(Map.of());
    }

    private CountedRequirement counted(String id) {
        CountedRequirement requirement = new CountedRequirement();
        requirement.setId(id);
        return requirement;
    }

    @Test
    void creditsTheSupportedRequirement() {
        offer(counted(MATCHING_ID));

        listener.onCompleted(context, CountedRequirement.class, counting(3));

        assertEquals(3.0, progress.get(MATCHING_ID).toDouble(), 1e-9,
                "the delegate must still be credited the full count");
    }

    /**
     * The bracket is the whole point of the change, and an empty reaction block cannot show it ran.
     * Counting the completion reads pins it: one on each side of the credit for one requirement.
     */
    @Test
    void readsCompletionOnBothSidesOfTheCredit() {
        offer(counted(MATCHING_ID));

        listener.onCompleted(context, CountedRequirement.class, counting(3));

        assertEquals(2, handler.completionReads,
                "completion must be read once before the credit and once after it");
    }

    /** A null count bails before the delegate is even resolved, so nothing may be read. */
    @Test
    void countAbsent_creditsNothingAndReadsNoCompletion() {
        offer(counted(MATCHING_ID));

        listener.onCompleted(context, CountedRequirement.class, withoutCount());

        assertTrue(progress.isEmpty(), "no count means no credit, found: " + progress);
        assertEquals(0, handler.completionReads,
                "the bracket must not read completion for a requirement that is not credited");
    }

    /**
     * The unsupported requirement has to be filtered out before the bracket, or the listener would
     * ask the handler about a requirement it is not about to credit.
     */
    @Test
    void unsupportedRequirement_isNeitherCreditedNorRead() {
        offer(counted(MATCHING_ID), counted(OTHER_ID));

        listener.onCompleted(context, CountedRequirement.class, counting(1));

        assertTrue(progress.containsKey(MATCHING_ID), "the supported requirement must be credited");
        assertEquals(1, progress.size(), "the unsupported requirement must not be credited, found: " + progress);
        assertEquals(2, handler.completionReads,
                "completion must only be read for the requirement that is credited");
    }

    /**
     * A requirement type no handler resolves cannot answer a completion read, so the bracket throws
     * before the delegate is written. This is reachable in production: {@code RebirthService} calls
     * the all-contexts overload with {@code RebornRequirement}, whose handler only supports
     * {@code PlayerRequirementContext}, so a quest holding one fails on every rebirth.
     */
    @Test
    void requirementWithNoHandler_throwsBeforeTheCredit() {
        UntrackedRequirement untracked = new UntrackedRequirement();
        untracked.setId(MATCHING_ID);
        offer(untracked);

        assertThrows(IllegalStateException.class,
                () -> listener.onCompleted(context, UntrackedRequirement.class, counting(1)),
                "an unresolvable pair must surface rather than credit silently");
        assertTrue(progress.isEmpty(), "the throw must precede the credit, found: " + progress);
    }

    /** The production entry point: the service finds the listener and credits through it. */
    @Test
    void throughTheService_theRequirementIsCreditedAndBracketed() {
        offer(counted(MATCHING_ID));

        requirementService.callListeners(context, CountedRequirement.class, counting(2));

        assertEquals(2.0, progress.get(MATCHING_ID).toDouble(), 1e-9,
                "the service must reach the same credit the direct call makes");
        assertEquals(2, handler.completionReads,
                "the service path must take the same bracket as the direct call");
    }

    @Test
    void notifiesTheCompletedListenerOnTheCrossing() {
        offer(counted(MATCHING_ID));

        listener.onCompleted(context, CountedRequirement.class, counting(3));

        assertEquals(List.of(MATCHING_ID), completed.requirementIds(),
                "the credit that finished the requirement must announce it");
    }

    /**
     * The "before" read is the only thing separating a first completion from a later one. Without it
     * a requirement credited past its target — a repeatable quest step, a second loot box — would
     * re-announce itself every time, and anything reacting by advancing or claiming would run twice.
     */
    @Test
    void doesNotNotifyAgainWhenAnAlreadyCompleteRequirementIsCredited() {
        offer(counted(MATCHING_ID));

        listener.onCompleted(context, CountedRequirement.class, counting(3));
        listener.onCompleted(context, CountedRequirement.class, counting(1));

        assertEquals(List.of(MATCHING_ID), completed.requirementIds(),
                "only the crossing may be announced, not every credit past the target");
        assertEquals(4, handler.completionReads, "both credits must still be bracketed");
    }

    @Test
    void doesNotNotifyWhileTheRequirementStaysIncomplete() {
        offer(counted(MATCHING_ID));

        listener.onCompleted(context, CountedRequirement.class, counting(1));

        assertTrue(completed.requirementIds().isEmpty(), "a requirement still short of its target"
                + " has not completed, found: " + completed.requirementIds());
    }

    /**
     * {@code RequirementService#callCompletedListeners} fans out over the registered listeners and
     * must reach only the ones whose context type matches, which is what the generic parameter is
     * read for.
     */
    @Test
    void callCompletedListeners_reachesOnlySupportingListeners() {
        OtherContextCompletedListener otherContextCompleted = new OtherContextCompletedListener();
        requirementService.registerCompletedListener(otherContextCompleted);

        requirementService.callCompletedListeners(context, counted(MATCHING_ID));

        assertEquals(List.of(MATCHING_ID), completed.requirementIds(),
                "the matching listener must be notified");
        assertTrue(otherContextCompleted.requirementIds().isEmpty(),
                "a listener declared for another context type must not be, found: "
                        + otherContextCompleted.requirementIds());
    }

    /** {@code Requirement} is abstract and carries nothing but an id, so a subclass is enough. */
    private static final class CountedRequirement extends Requirement {
    }

    /** A second type with no registered handler, standing in for a context-mismatched config entry. */
    private static final class UntrackedRequirement extends Requirement {
    }

    /** A context type no completed listener here is declared for, so {@code supports} must reject it. */
    private static final class OtherContext implements RequirementContext {

        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }

    }

    private static class Recorder {

        private final List<String> notified = new ArrayList<>();

        List<String> requirementIds() {
            return notified;
        }

    }

    private static final class RecordingCompletedListener extends Recorder
            implements RequirementCompletedListener<PlayerRequirementContext> {

        @Override
        public void onRequirementCompleted(PlayerRequirementContext context, Requirement requirement) {
            requirementIds().add(requirement.getId());
        }

    }

    private static final class OtherContextCompletedListener extends Recorder
            implements RequirementCompletedListener<OtherContext> {

        @Override
        public void onRequirementCompleted(OtherContext context, Requirement requirement) {
            requirementIds().add(requirement.getId());
        }

    }

    private static final class ProgressDelegate implements AbstractRequirementListener.Delegate<PlayerRequirementContext> {

        private final Map<String, BigNumber> progress;
        private final Collection<Requirement> requirements;

        ProgressDelegate(Map<String, BigNumber> progress, Collection<Requirement> requirements) {
            this.progress = progress;
            this.requirements = requirements;
        }

        @Override
        public Collection<Requirement> getRequirements(PlayerRequirementContext context) {
            return requirements;
        }

        @Override
        public void addProgress(PlayerRequirementContext context,
                                Requirement requirement,
                                BigNumber count) {
            progress.merge(requirement.getId(), count, BigNumber::add);
        }

    }

    /**
     * Counts completion reads instead of results. {@code isCompleted} is overridden rather than
     * {@code getCompleted} because the default {@code getProgress} calls the latter twice per
     * {@code isCompleted}, which would make the count reflect that shape rather than the bracket.
     */
    private static final class CompletionSpy
            implements RequirementHandler<PlayerRequirementContext, CountedRequirement> {

        private final Map<String, BigNumber> progress;
        private int completionReads;

        CompletionSpy(Map<String, BigNumber> progress) {
            this.progress = progress;
        }

        @Override
        public BigNumber getRequired(CountedRequirement requirement) {
            return REQUIRED;
        }

        @Override
        public BigNumber getCompleted(PlayerRequirementContext context, CountedRequirement requirement) {
            return progress.getOrDefault(requirement.getId(), BigNumber.ZERO);
        }

        @Override
        public boolean isCompleted(PlayerRequirementContext context, CountedRequirement requirement) {
            completionReads++;
            return RequirementHandler.super.isCompleted(context, requirement);
        }

    }

    private static final class RecordingListener extends AbstractRequirementListener<PlayerRequirementContext> {

        RecordingListener(RequirementService requirementService) {
            super(requirementService);
        }

        @Override
        protected boolean supports(Requirement requirement, Context context) {
            return MATCHING_ID.equals(requirement.getId());
        }

        @Override
        protected BigNumber getCount(Context context) {
            return context.getData(COUNT_KEY);
        }

    }

}