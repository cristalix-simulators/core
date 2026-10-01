package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbstractRequirementHandlerTest {

    static class TestContextA implements RequirementContext {
        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }
    }

    static class TestContextB implements RequirementContext {
        @Override
        public SimulatorPlayer getSimulatorPlayer() {
            return null;
        }
    }

    static class StubHandler extends AbstractRequirementHandler<RequirementContext, GoToPointRequirement> {
        @Override
        public BigNumber getRequired(GoToPointRequirement requirement) {
            return new BigNumber(1);
        }
    }

    private static RequirementHandler<TestContextA, GoToPointRequirement> delegateForA() {
        return new RequirementHandler<TestContextA, GoToPointRequirement>() {
            @Override
            public BigNumber getRequired(GoToPointRequirement requirement) {
                return new BigNumber(1);
            }

            @Override
            public BigNumber getCompleted(TestContextA context, GoToPointRequirement requirement) {
                return BigNumber.ZERO;
            }
        };
    }

    @Test
    @DisplayName("double-brace handler supports matching requirement and context")
    void anonymousHandlerSupportsMatchingRequirement() {
        // given
        StubHandler handler = new StubHandler() {{
            addDelegate(delegateForA());
        }};

        // when / then
        assertTrue(handler.supports(new TestContextA(), new GoToPointRequirement()));
    }

    @Test
    @DisplayName("double-brace handler rejects other requirement type")
    void anonymousHandlerRejectsOtherRequirementType() {
        // given
        StubHandler handler = new StubHandler() {{
            addDelegate(delegateForA());
        }};

        // when / then
        assertFalse(handler.supports(new TestContextA(), new AwakeObjectRequirement()));
    }

    @Test
    @DisplayName("double-brace handler rejects context no delegate supports")
    void anonymousHandlerRejectsUnsupportedContext() {
        // given
        StubHandler handler = new StubHandler() {{
            addDelegate(delegateForA());
        }};

        // when / then
        assertFalse(handler.supports(new TestContextB(), new GoToPointRequirement()));
    }

    @Test
    @DisplayName("direct handler supports matching requirement and context")
    void directHandlerSupportsMatchingRequirement() {
        // given
        StubHandler handler = new StubHandler();
        handler.addDelegate(delegateForA());

        // when / then
        assertTrue(handler.supports(new TestContextA(), new GoToPointRequirement()));
        assertFalse(handler.supports(new TestContextA(), new AwakeObjectRequirement()));
    }
}
