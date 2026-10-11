package dev.matswuuu.simulator.quest.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestMenu;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractQuestEventListener implements Listener {

    private final QuestMenu questMenu;

    public PlayerFlexibleNpcInteractQuestEventListener(QuestMenu questMenu) {
        this.questMenu = questMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.hasMetadata("questMenu")) return;

        String branchId = npc.getMetadata("questBranch");
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        questMenu.open(simulatorPlayer, branchId);
    }

}
