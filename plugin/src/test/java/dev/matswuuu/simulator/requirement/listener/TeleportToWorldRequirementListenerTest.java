package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.RebornRequirement;
import dev.matswuuu.simulator.requirement.config.TeleportToWorldRequirement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TeleportToWorldRequirementListenerTest {

    private static TeleportToWorldRequirement requirement(String id, String worldName) {
        TeleportToWorldRequirement requirement = new TeleportToWorldRequirement();
        requirement.setId(id);
        requirement.setWorldName(worldName);
        return requirement;
    }

    private static RequirementListener.Context teleportTo(String worldName) {
        return new RequirementListener.Context(Map.of(
                TeleportToWorldRequirement.WORLD_NAME, worldName));
    }

    @Test
    @DisplayName("a teleport credits the requirement pinned to that world exactly once")
    void teleportCreditsMatchingWorld() {
        // given
        TeleportToWorldRequirement matching = requirement("matching", "arena");
        RecordingDelegate delegate = new RecordingDelegate(List.of(matching));
        TeleportToWorldRequirementListener listener = new TeleportToWorldRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), TeleportToWorldRequirement.class,
                teleportTo("arena"));

        // then
        assertEquals(List.of("matching"), delegate.progressIds());
        assertEquals(1.0, delegate.calls().getFirst().count().toDouble());
    }

    @Test
    @DisplayName("a teleport skips a requirement pinned to another world")
    void teleportSkipsOtherWorld() {
        // given
        TeleportToWorldRequirement other = requirement("other", "village");
        RecordingDelegate delegate = new RecordingDelegate(List.of(other));
        TeleportToWorldRequirementListener listener = new TeleportToWorldRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), TeleportToWorldRequirement.class,
                teleportTo("arena"));

        // then
        assertEquals(List.of(), delegate.progressIds());
    }

    @Test
    @DisplayName("a teleport skips requirements of another type")
    void teleportSkipsOtherType() {
        // given
        RebornRequirement reborn = new RebornRequirement();
        reborn.setId("reborn");
        RecordingDelegate delegate = new RecordingDelegate(List.of(reborn));
        TeleportToWorldRequirementListener listener = new TeleportToWorldRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), TeleportToWorldRequirement.class,
                teleportTo("arena"));

        // then
        assertEquals(List.of(), delegate.progressIds());
    }

}
