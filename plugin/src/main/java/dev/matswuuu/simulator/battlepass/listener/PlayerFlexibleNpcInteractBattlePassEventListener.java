package dev.matswuuu.simulator.battlepass.listener;

import dev.matswuuu.simulator.battlepass.BattlePassMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractBattlePassEventListener implements Listener {

    private final BattlePassMenu battlePassMenu;

    public PlayerFlexibleNpcInteractBattlePassEventListener(BattlePassMenu battlePassMenu) {
        this.battlePassMenu = battlePassMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.hasMetadata("battlePassMenu")) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        battlePassMenu.open(simulatorPlayer);
    }

}
