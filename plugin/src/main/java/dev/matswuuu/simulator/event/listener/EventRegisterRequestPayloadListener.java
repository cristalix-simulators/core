package dev.matswuuu.simulator.event.listener;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

@Slf4j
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
        var future = eventService.register(simulatorPlayer, payload.getEventId());
        menuService.handleError(simulatorPlayer, future)
                .thenAccept(success -> {
                    if (success) {
                        NotificationService.success(simulatorPlayer, SimulatorI18n.EVENT_REGISTRATION_SUCCESS);
                    }
                });
    }

}
