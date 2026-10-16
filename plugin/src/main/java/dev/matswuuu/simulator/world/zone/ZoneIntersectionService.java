package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.payload.ZoneData;
import dev.matswuuu.world.zone.WorldZone;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;

@Slf4j
public class ZoneIntersectionService implements Listener {

    @Getter
    private final Set<ZoneIntersectionListener<?>> listeners = new HashSet<>();

    public ZoneIntersectionService() {

    }

    public Optional<ZoneIntersectionListener<?>> getListener(String zoneName) {
        return listeners.stream()
                .filter(listener -> listener.getZoneName().equals(zoneName))
                .findFirst();
    }

    /**
     * Applies a client-reported zone transition after the caller verified it.
     *
     * <p>The client checks intersections every tick against the zones the server sent on world
     * change and reports enter/exit deltas; this method is the server side of that flow. It
     * re-runs each interested listener's {@code isIntersecting} as a guard, so a forged or stale
     * report never fires {@code onEnter} or {@code onExit}. There is no polling loop: without a
     * client report nothing is evaluated.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void handleTransition(SimulatorPlayer simulatorPlayer, String zoneName, boolean entered) {
        for (ZoneIntersectionListener listener : listeners) {
            String interested = listener.getZoneName();
            if (interested != null && !interested.equals(zoneName)) {
                continue;
            }

            boolean inside = listener.isIntersecting(simulatorPlayer);
            if (inside != entered) {
                log.warn("Rejected zone transition failing the guard. playerId={}, zoneName={}, entered={}, inside={}",
                        simulatorPlayer.getId(), zoneName, entered, inside);
                continue;
            }

            UUID playerId = simulatorPlayer.getId();
            Set<UUID> playersInZone = listener.getPlayersInZone();
            if (entered && playersInZone.add(playerId)) {
                listener.onEnter(simulatorPlayer);
            } else if (!entered && playersInZone.remove(playerId)) {
                listener.onExit(simulatorPlayer);
            }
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

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        forget(event.getPlayer());
    }

    /**
     * Forgets tracked zone memberships when the player leaves the world they were checked in.
     *
     * <p>The client replaces its zone set on every world change without sending exits for the old
     * world, so without this the server would keep the player marked as inside forever and the
     * next verified enter would be swallowed as a duplicate.
     */
    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        forget(event.getPlayer());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void forget(Player player) {
        UUID playerId = player.getUniqueId();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) return;

        for (ZoneIntersectionListener listener : listeners) {
            if (listener.getPlayersInZone().remove(playerId)) {
                listener.onExit(simulatorPlayer);
            }
        }
    }

}
