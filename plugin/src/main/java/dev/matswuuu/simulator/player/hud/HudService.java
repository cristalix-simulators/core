package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.ShowHudInfoPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.display.Display;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.*;
import java.util.function.Function;

public class HudService {

    private final Map<UUID, Cache> caches = new HashMap<>();
    private final Map<String, Function<SimulatorPlayer, ?>> providers = new HashMap<>();
    private final MessageService messageService;

    public HudService(MessageService messageService) {
        this.messageService = messageService;
    }

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void registerDataProvider(String id, Function<T, ?> provider) {
        providers.put(id, simulatorPlayer -> provider.apply((T) simulatorPlayer));
    }

    public void updateHud() {
        Set<UUID> onlineIds = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (!simulatorPlayer.isModsLoaded()) continue;

            onlineIds.add(simulatorPlayer.getId());
            updateHud(simulatorPlayer);
        }
        caches.keySet().retainAll(onlineIds);
    }

    private void updateHud(SimulatorPlayer simulatorPlayer) {
        Map<String, Object> data = new HashMap<>();
        for (var e : providers.entrySet()) {
            Object o = e.getValue().apply(simulatorPlayer);
            data.put(e.getKey(), o);
        }

        Cache cache = new Cache(data);
        Cache existing = caches.get(simulatorPlayer.getId());

        if (!cache.equals(existing)) {
            caches.put(simulatorPlayer.getId(), cache);

            var payload = new UpdateHudPayload(data);
            messageService.send(simulatorPlayer.getPlayer(), "sim:update-hud", payload);
        }
    }

    public void setHudInfo(SimulatorPlayer simulatorPlayer,
                           Display display,
                           String text,
                           Duration lifetime,
                           Object... args) {
        var payload = new ShowHudInfoPayload();
        payload.setDisplay(display);
        payload.setLifetime(lifetime);
        payload.setText(NotificationService.format(text, args));
        messageService.send(simulatorPlayer.getPlayer(), "sim:show-hud", payload);
    }

    public void setHudInfo(SimulatorPlayer simulatorPlayer,
                           Display display,
                           String text,
                           Object... args) {
        setHudInfo(simulatorPlayer, display, text, Duration.ZERO, args);
    }

    public void removeHudInfo(SimulatorPlayer simulatorPlayer) {
        setHudInfo(simulatorPlayer, null, "", Duration.ofSeconds(-1));
    }

    private record Cache(Map<String, Object> data) {

    }

}
