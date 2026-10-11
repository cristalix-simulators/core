package dev.matswuuu.simulator.rebirth.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.RebirthMenu;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractRebirthEventListener implements Listener {

    private static final String METADATA_KEY = "rebirth-menu";

    private final RebirthMenu rebirthMenu;

    public PlayerFlexibleNpcInteractRebirthEventListener(RebirthMenu rebirthMenu) {
        this.rebirthMenu = rebirthMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.getBoolean(METADATA_KEY)) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        rebirthMenu.open(simulatorPlayer);
    }

}
