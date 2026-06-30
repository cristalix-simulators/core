package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.Function;

public class HudUpdater {

    private final Map<UUID, Cache> caches = new HashMap<>();
    private final Map<String, Function<SimulatorPlayer, ?>> providers = new HashMap<>();
    private final MessageService messageService;

    public HudUpdater(MessageService messageService) {
        this.messageService = messageService;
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

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void registerDataProvider(String id, Function<T, ?> provider) {
        providers.put(id, simulatorPlayer -> provider.apply((T) simulatorPlayer));
    }

    private record Cache(Map<String, Object> data) {

    }

}
