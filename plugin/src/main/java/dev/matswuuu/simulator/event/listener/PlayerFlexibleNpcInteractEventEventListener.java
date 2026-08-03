package dev.matswuuu.simulator.event.listener;

import dev.matswuuu.simulator.event.EventMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractEventEventListener implements Listener {

    private static final String METADATA_KEY = "event-menu";

    private final EventMenu eventMenu;

    public PlayerFlexibleNpcInteractEventEventListener(EventMenu eventMenu) {
        this.eventMenu = eventMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.hasMetadata(METADATA_KEY)) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        eventMenu.open(simulatorPlayer);
    }

}
