package dev.matswuuu.simulator.guide.listener;

import dev.matswuuu.simulator.guide.GuideMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractGuideEventListener implements Listener {

    private static final String METADATA_KEY = "guideMenu";

    private final GuideMenu guideMenu;

    public PlayerFlexibleNpcInteractGuideEventListener(GuideMenu guideMenu) {
        this.guideMenu = guideMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.getBoolean(METADATA_KEY)) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        guideMenu.open(simulatorPlayer);
    }

}
