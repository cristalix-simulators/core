package dev.matswuuu.simulator.event.listener;

import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.event.EventStartPayload;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class EventStartPayloadListener {

    private final EventService eventService;

    public EventStartPayloadListener(EventService eventService) {
        this.eventService = eventService;
    }

    public void handle(EventStartPayload payload) {
        String eventId = payload.getEventId();
        eventService.getEventProperties(eventId)
                .ifPresentOrElse(
                        eventService::startEvent,
                        () -> log.warn("Received start for unknown event. eventId={}", eventId)
                );
    }

}
