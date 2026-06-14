package dev.matswuuu.simulator.player;

import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class HudUpdater {

    private final Map<UUID, Cache> caches = new HashMap<>();
    private final MessageService messageService;

    public HudUpdater(MessageService messageService) {
        this.messageService = messageService;
    }

    public void updateHud(SimulatorPlayer simulatorPlayer) {
        Map<String, Double> resources = simulatorPlayer.getResources().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().getValue()));

        Cache cache = new Cache(resources);
        Cache existing = caches.get(simulatorPlayer.getId());

        if (!cache.equals(existing)) {
            caches.put(simulatorPlayer.getId(), cache);

//            UpdateHudPayload payload = new UpdateHudPayload();
//            payload.setResources(resources);
//            messageService.send(simulatorPlayer.getPlayer(), ClashMineChannel.UPDATE_HUD, payload);
        }
    }

    public void updateHud() {
//        for (Player player : Bukkit.getOnlinePlayers()) {
//            GamePlayer gamePlayer = player.getBungeePlayer();
//            if (!gamePlayer.isModsLoaded()) continue;
//
//            updateHud(gamePlayer);
//        }
//        caches.keySet().retainAll(
//                Bukkit.getOnlinePlayers()
//                        .stream()
//                        .map(Player::getUniqueId)
//                        .collect(Collectors.toSet())
//        );
    }

    private record Cache(Map<String, Double> resources) {

    }

}
