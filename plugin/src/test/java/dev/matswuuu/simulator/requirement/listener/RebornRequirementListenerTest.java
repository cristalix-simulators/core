package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.requirement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RebornRequirementListenerTest {

    private static RebornRequirement requirement(String id, int times) {
        RebornRequirement requirement = new RebornRequirement();
        requirement.setId(id);
        requirement.setTimes(times);
        return requirement;
    }

    private static RequirementListener.Context reborn() {
        return new RequirementListener.Context(java.util.Map.of());
    }

    @Test
    @DisplayName("reborning credits every reborn requirement once")
    void rebornCreditsEveryRebornRequirement() {
        // given
        RecordingDelegate delegate = new RecordingDelegate(
                List.of(requirement("first", 1), requirement("second", 4)));
        RebornRequirementListener listener = new RebornRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), RebornRequirement.class, reborn());

        // then
        assertEquals(List.of("first", "second"), delegate.progressIds());
    }

    @Test
    @DisplayName("reborning credits one, never the required times")
    void rebornCreditsOnePerReborn() {
        // given
        RecordingDelegate delegate = new RecordingDelegate(List.of(requirement("r", 4)));
        RebornRequirementListener listener = new RebornRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), RebornRequirement.class, reborn());

        // then
        assertEquals(1.0, delegate.calls().getFirst().count().toDouble());
    }

    @Test
    @DisplayName("reborning skips requirements of another type")
    void rebornSkipsOtherType() {
        // given
        JoinEventRequirement joinEvent = new JoinEventRequirement();
        joinEvent.setId("join-event");
        joinEvent.setTimes(1);
        RecordingDelegate delegate = new RecordingDelegate(List.of(joinEvent));
        RebornRequirementListener listener = new RebornRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), RebornRequirement.class, reborn());

        // then
        assertEquals(List.of(), delegate.progressIds());
    }

}
