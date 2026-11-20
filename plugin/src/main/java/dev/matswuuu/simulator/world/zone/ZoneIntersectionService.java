package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.payload.WorldZonesPayload;
import dev.matswuuu.simulator.world.payload.ZoneData;
import dev.matswuuu.simulator.world.payload.ZoneUpdatePayload;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;
import java.util.function.Function;

@Slf4j
public class ZoneIntersectionService implements Listener {

    private final Map<String, ZoneIntersectionListener<?>> listeners = new HashMap<>();
    private final MessageService messageService;

    public ZoneIntersectionService(MessageService messageService) {
        this.messageService = messageService;
    }

    public Collection<ZoneIntersectionListener<?>> getListeners() {
        return Collections.unmodifiableCollection(listeners.values());
    }

    public Optional<ZoneIntersectionListener<?>> getListener(String zoneName) {
        return Optional.ofNullable(listeners.get(zoneName));
    }

    /**
     * Applies a client-reported zone transition after the caller verified it.
     *
     * <p>The client checks intersections every tick against the zones the server sent on world
     * change and reports enter/exit deltas; this method is the server side of that flow. It
     * re-runs the {@code isIntersecting} of the single listener registered under
     * {@code zoneName} as a guard, so a forged or stale report never fires {@code onEnter} or
     * {@code onExit}. There is no polling loop: without a client report nothing is evaluated.
     *
     * @return {@code true} if the transition was applied, i.e. {@code onEnter} or {@code onExit}
     *         fired; {@code false} if the zone is unknown or invisible to the player, the guard
     *         failed, or the player was already tracked in that state
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public boolean handleTransition(SimulatorPlayer simulatorPlayer, String zoneName, boolean entered) {
        ZoneIntersectionListener listener = listeners.get(zoneName);
        if (listener == null) {
            log.warn("Rejected zone transition for unknown zone. playerId={}, zoneName={}, entered={}",
                    simulatorPlayer.getId(), zoneName, entered);
            return false;
        }

        if (!listener.isVisibleTo(simulatorPlayer)) {
            log.warn("Rejected zone transition for invisible zone. playerId={}, zoneName={}, entered={}",
                    simulatorPlayer.getId(), zoneName, entered);
            return false;
        }

        boolean inside = listener.isIntersecting(simulatorPlayer);
        if (inside != entered) {
            log.warn("Rejected zone transition failing the guard. playerId={}, zoneName={}, entered={}, inside={}",
                    simulatorPlayer.getId(), zoneName, entered, inside);
            return false;
        }

        UUID playerId = simulatorPlayer.getId();
        Set<UUID> playersInZone = listener.getPlayersInZone();
        if (entered && playersInZone.add(playerId)) {
            listener.onEnter(simulatorPlayer);
            return true;
        }
        if (!entered && playersInZone.remove(playerId)) {
            listener.onExit(simulatorPlayer);
            return true;
        }

        log.debug("Ignored duplicate zone transition. playerId={}, zoneName={}, entered={}",
                simulatorPlayer.getId(), zoneName, entered);
        return false;
    }

    /**
     * Sends every zone of {@code simulatorWorld} that is visible to the player, replacing the
     * client's tracked set. Does nothing if {@code simulatorWorld} is {@code null}.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void sendZones(SimulatorPlayer simulatorPlayer, SimulatorWorld simulatorWorld) {
        if (simulatorWorld == null) {
            return;
        }

        World world = simulatorWorld.getMap().getWorld();
        List<ZoneData> zones = new ArrayList<>();
        for (ZoneIntersectionListener listener : listeners.values()) {
            if (listener.getZone().getWorld() == world && listener.isVisibleTo(simulatorPlayer)) {
                zones.add(ZoneDataMapper.from(listener.getZoneName(), listener.getZone()));
            }
        }
        var payload = new WorldZonesPayload(simulatorWorld.getId(), zones);
        messageService.send(simulatorPlayer.getPlayer(), WorldZonesPayload.CHANNEL, payload);
    }

    /**
     * Registers the listener and pushes its zone to every online player with mods loaded who is
     * currently in the zone's world and can see it.
     *
     * <p>Main thread only: the registry is a plain {@link HashMap}.
     *
     * @throws IllegalStateException if a listener with the same zone name is already registered
     */
    public void addListener(ZoneIntersectionListener<?> listener) {
        String zoneName = Objects.requireNonNull(listener.getZoneName(), "zoneName");
        if (listeners.putIfAbsent(zoneName, listener) != null) {
            throw new IllegalStateException("Zone intersection listener is already registered. zoneName=" + zoneName);
        }

        ZoneData zoneData = ZoneDataMapper.from(zoneName, listener.getZone());
        broadcastUpdate(listener, true, worldId -> new ZoneUpdatePayload(
                worldId, List.of(zoneData), List.of()));
    }

    /**
     * Unregisters the listener, tells every client in its zone's world to drop it, and fires
     * {@code onExit} for every player still tracked inside it.
     *
     * <p>The removal is sent regardless of {@code isVisibleTo}: visibility may have changed since
     * the zone was sent, and clients ignore names they do not track.
     *
     * <p>Main thread only: the registry is a plain {@link HashMap}. Safe to call from another
     * listener's {@code onEnter}/{@code onExit}. When called from this listener's own
     * {@code onEnter}, {@code onExit} for that player runs nested inside it, before
     * {@code onEnter} returns.
     */
    public <T extends SimulatorPlayer> void removeListener(ZoneIntersectionListener<T> listener) {
        String zoneName = listener.getZoneName();
        if (!listeners.remove(zoneName, listener)) {
            return;
        }

        broadcastUpdate(listener, false, worldId -> new ZoneUpdatePayload(
                worldId, List.of(), List.of(zoneName)));

        Set<UUID> playersInZone = listener.getPlayersInZone();
        List<UUID> trackedPlayerIds = new ArrayList<>(playersInZone);
        playersInZone.clear();
        for (UUID playerId : trackedPlayerIds) {
            T simulatorPlayer = SimulatorPlayer.get(playerId);
            if (simulatorPlayer != null) {
                listener.onExit(simulatorPlayer);
            }
        }
    }

    /**
     * Sends an update to every online player with mods loaded who is currently in the zone's
     * world; with {@code onlyVisible}, only to those the listener reports the zone visible to.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void broadcastUpdate(ZoneIntersectionListener listener, boolean onlyVisible,
                                 Function<String, ZoneUpdatePayload> payloadFactory) {
        World world = listener.getZone().getWorld();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null || !simulatorPlayer.isModsLoaded()) {
                continue;
            }

            SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
            if (simulatorWorld == null || simulatorWorld.getMap().getWorld() != world) {
                continue;
            }
            if (onlyVisible && !listener.isVisibleTo(simulatorPlayer)) {
                continue;
            }

            ZoneUpdatePayload payload = payloadFactory.apply(simulatorWorld.getId());
            messageService.send(player, ZoneUpdatePayload.CHANNEL, payload);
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

        // Copy: an onExit callback may add or remove listeners at runtime.
        for (ZoneIntersectionListener listener : new ArrayList<>(listeners.values())) {
            if (listener.getPlayersInZone().remove(playerId)) {
                listener.onExit(simulatorPlayer);
            }
        }
    }

}
