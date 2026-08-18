package dev.matswuuu.simulator.event;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.event.config.EventProperties;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Optional;

public class EventMenu {

    private final EventService eventService;
    private final MessageService messageService;

    public EventMenu(EventService eventService, MessageService messageService) {
        this.eventService = eventService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        getEventMenuView().ifPresent(view -> {
            EventMenuPayload payload = new EventMenuPayload();
            payload.setEventId(view.properties().getId());
            payload.setDisplayName(view.properties().getDisplayName());
            payload.setDescription(view.properties().getDescription());
            payload.setPreviewTexture(view.properties().getPreviewTexture());
            payload.setTags(view.properties().getTags());
            payload.setState(view.state());
            payload.setTimeLeft(view.timeLeft());
            messageService.send(simulatorPlayer.getPlayer(), EventMenuPayload.OPEN_MENU, payload);
        });
    }

    private Optional<EventMenuView> getEventMenuView() {
        Optional<EventData> current = eventService.getCurrentEvent();
        if (current.isPresent()) {
            EventData eventData = current.get();
            return Optional.of(new EventMenuView(eventData.getProperties(), eventData.getState(), -1L));
        }
        return eventService.getNextEvent()
                .map(properties -> new EventMenuView(properties, EventState.NEXT,
                        Duration.between(LocalTime.now(), properties.getNextTime()).toMillis()));
    }

    private record EventMenuView(EventProperties properties, EventState state, long timeLeft) {
    }

}
