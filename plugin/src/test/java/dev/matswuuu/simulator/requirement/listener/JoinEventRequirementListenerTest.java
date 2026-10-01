package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.requirement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JoinEventRequirementListenerTest {

    private static JoinEventRequirement requirement(String id, String eventId, int times) {
        JoinEventRequirement requirement = new JoinEventRequirement();
        requirement.setId(id);
        requirement.setEventId(eventId);
        requirement.setTimes(times);
        return requirement;
    }

    private static RequirementListener.Context joinEvent(String eventId) {
        return new RequirementListener.Context(Map.of(JoinEventRequirement.EVENT_ID, eventId));
    }

    @Test
    @DisplayName("joining an event credits the requirement pinned to that event")
    void joinCreditsMatchingEvent() {
        // given
        RecordingDelegate delegate = new RecordingDelegate(List.of(requirement("pinned", "duel", 3)));
        JoinEventRequirementListener listener = new JoinEventRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), JoinEventRequirement.class,
                joinEvent("duel"));

        // then
        assertEquals(List.of("pinned"), delegate.progressIds());
    }

    @Test
    @DisplayName("a null event id means any event, so joining credits it too")
    void joinCreditsAnyEventRequirement() {
        // given
        RecordingDelegate delegate = new RecordingDelegate(List.of(requirement("any", null, 5)));
        JoinEventRequirementListener listener = new JoinEventRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), JoinEventRequirement.class,
                joinEvent("duel"));

        // then
        assertEquals(List.of("any"), delegate.progressIds());
    }

    @Test
    @DisplayName("joining an event skips a requirement pinned to a different event")
    void joinSkipsOtherEvent() {
        // given
        RecordingDelegate delegate = new RecordingDelegate(List.of(requirement("other", "race", 3)));
        JoinEventRequirementListener listener = new JoinEventRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), JoinEventRequirement.class,
                joinEvent("duel"));

        // then
        assertEquals(List.of(), delegate.progressIds());
    }

    @Test
    @DisplayName("joining an event skips requirements of another type")
    void joinSkipsOtherType() {
        // given
        RebornRequirement reborn = new RebornRequirement();
        reborn.setId("reborn");
        RecordingDelegate delegate = new RecordingDelegate(List.of(reborn));
        JoinEventRequirementListener listener = new JoinEventRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), JoinEventRequirement.class,
                joinEvent("duel"));

        // then
        assertEquals(List.of(), delegate.progressIds());
    }

    @Test
    @DisplayName("each participation is worth one, not the required times")
    void joinCreditsOnePerParticipation() {
        // given
        RecordingDelegate delegate = new RecordingDelegate(List.of(requirement("pinned", "duel", 3)));
        JoinEventRequirementListener listener = new JoinEventRequirementListener();
        listener.addDelegate(delegate);

        // when
        listener.onCompleted(new GuideRequirementContext(null), JoinEventRequirement.class,
                joinEvent("duel"));

        // then
        assertEquals(1.0, delegate.calls().getFirst().count().toDouble());
    }

}
