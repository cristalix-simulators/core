package dev.matswuuu.simulator.awakening.listener;

import dev.matswuuu.simulator.awakening.AwakeningMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Collection;
import java.util.List;

public class PlayerFlexibleNpcInteractAwakeningEventListener implements Listener {

    private static final String METADATA_KEY = "awakening-machine";

    private final AwakeningMenu awakeningMenu;

    public PlayerFlexibleNpcInteractAwakeningEventListener(AwakeningMenu awakeningMenu) {
        this.awakeningMenu = awakeningMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.hasMetadata(METADATA_KEY)) return;

        String machineId = npc.getMetadata(METADATA_KEY);

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        awakeningMenu.open(simulatorPlayer, machineId);
    }

}
