package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.TeleportWorldMenu;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractWorldEventListener implements Listener {

    private static final String METADATA_KEY = "teleport-world-menu";

    private final TeleportWorldMenu teleportWorldMenu;

    public PlayerFlexibleNpcInteractWorldEventListener(TeleportWorldMenu teleportWorldMenu) {
        this.teleportWorldMenu = teleportWorldMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.getBoolean(METADATA_KEY)) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        teleportWorldMenu.open(simulatorPlayer);
    }

}
