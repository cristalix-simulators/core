package dev.matswuuu.simulator.event.listener;

import dev.matswuuu.simulator.event.EventMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionListener;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

/**
 * Opens the event menu when the player enters a portal zone.
 *
 * <p>One instance is registered per portal zone, each carrying its own zone and its name, so the
 * guard checks exactly the zone the client reported instead of looking a zone up by world.
 */
@Slf4j
public class EventPortalZoneListener extends ZoneIntersectionListener<SimulatorPlayer> {

    private final WorldZone zone;
    private final EventMenu eventMenu;

    public EventPortalZoneListener(WorldZone zone, EventMenu eventMenu) {
        this.zone = zone;
        this.eventMenu = eventMenu;
    }

    @Override
    public String getZoneName() {
        return zone.getName() + zone.getWorld().getUID();
    }

    @Override
    public boolean isIntersecting(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        return player != null && zone.contains(player.getLocation());
    }

    @Override
    public void onEnter(SimulatorPlayer simulatorPlayer) {
        eventMenu.open(simulatorPlayer);
        log.info("Player entered event portal. playerId={}, zoneName={}",
                simulatorPlayer.getId(), zone.getName());
    }

    @Override
    public void onExit(SimulatorPlayer simulatorPlayer) {
    }

}
