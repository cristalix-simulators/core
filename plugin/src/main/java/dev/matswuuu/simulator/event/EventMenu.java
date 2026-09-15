package dev.matswuuu.simulator.event;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.event.config.EventProperties;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class EventMenu {

    private final EventService eventService;
    private final MessageService messageService;

    public EventMenu(EventService eventService, MessageService messageService) {
        this.eventService = eventService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        List<EventMenuPayload.EventInfo> events = getAllEventInfos();
        if (events.isEmpty()) {
            return;
        }
        EventMenuPayload payload = new EventMenuPayload();
        payload.setEvents(events);
        messageService.send(simulatorPlayer.getPlayer(), EventMenuPayload.OPEN_MENU, payload);
    }

    private List<EventMenuPayload.EventInfo> getAllEventInfos() {
        LocalTime now = LocalTime.now();
        Set<String> activeIds = eventService.getActiveEvents().stream()
                .map(event -> event.getProperties().getId())
                .collect(Collectors.toSet());

        List<EventMenuPayload.EventInfo> events = new ArrayList<>();
        for (EventData activeEvent : eventService.getActiveEvents()) {
            events.add(toInfo(activeEvent.getProperties(), activeEvent.getState(), -1L));
        }
        for (String eventId : eventService.getEventIds()) {
            if (activeIds.contains(eventId)) {
                continue;
            }
            EventProperties properties = eventService.requireEventProperties(eventId);
            long timeLeft = Duration.between(now, properties.getNextTime()).toMillis();
            events.add(toInfo(properties, EventState.NEXT, timeLeft));
        }
        events.sort(Comparator.comparingLong((EventMenuPayload.EventInfo info) -> timeRank(info.getTimeLeft()))
                .thenComparing(EventMenuPayload.EventInfo::getEventId));
        return events;
    }

    private static long timeRank(long timeLeft) {
        return timeLeft == -1 ? Long.MIN_VALUE : timeLeft;
    }

    private static EventMenuPayload.EventInfo toInfo(EventProperties properties, EventState state, long timeLeft) {
        EventMenuPayload.EventInfo info = new EventMenuPayload.EventInfo();
        info.setEventId(properties.getId());
        info.setDisplayName(properties.getDisplayName());
        info.setDescription(properties.getDescription());
        info.setPreviewTexture(properties.getPreviewTexture());
        info.setTags(properties.getTags());
        info.setState(state);
        info.setTimeLeft(timeLeft);
        return info;
    }

}
