package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ZoneIntersectionService implements Listener {

    private final Set<ZoneIntersectionListener<?>> listeners = new HashSet<>();

    public void updateStates() {
        for (ZoneIntersectionListener<?> listener : listeners) {
            listener.updateState();
        }
    }

    public void addListener(ZoneIntersectionListener<?> listener) {
        listeners.add(listener);
    }

    public <T extends SimulatorPlayer> void removeListener(ZoneIntersectionListener<T> listener) {
        listeners.remove(listener);
        for (UUID playerId : listener.getPlayersInZone()) {
            T simulatorPlayer = SimulatorPlayer.get(playerId);
            if (simulatorPlayer != null) {
                listener.onExit(simulatorPlayer);
            }
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        for (ZoneIntersectionListener listener : listeners) {
            if (listener.getPlayersInZone().contains(playerId)) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                listener.onExit(simulatorPlayer);
            }
        }
    }

}
