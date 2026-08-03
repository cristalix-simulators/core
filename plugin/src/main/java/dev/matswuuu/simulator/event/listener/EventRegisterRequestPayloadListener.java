package dev.matswuuu.simulator.event.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class EventRegisterRequestPayloadListener implements PayloadListener<EventMenuPayload> {

    private final EventService eventService;
    private final MenuService menuService;

    public EventRegisterRequestPayloadListener(EventService eventService,
                                               MenuService menuService) {
        this.eventService = eventService;
        this.menuService = menuService;
    }

    @Override
    public @NotNull String getChannel() {
        return EventMenuPayload.REGISTER_REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, EventMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        Optional<String> error = eventService.register(simulatorPlayer, payload.getEventId());
        if (error.isPresent()) {
            menuService.showError(simulatorPlayer, error.get());
            return;
        }

        NotificationService.send(simulatorPlayer, "Вы успешно зарегистрировались на событие");
    }

}
