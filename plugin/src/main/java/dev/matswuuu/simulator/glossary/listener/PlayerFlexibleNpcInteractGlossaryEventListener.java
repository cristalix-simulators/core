package dev.matswuuu.simulator.glossary.listener;

import dev.matswuuu.simulator.glossary.GlossaryMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractGlossaryEventListener implements Listener {

    private static final String METADATA_KEY = "glossary-menu";

    private final GlossaryMenu glossaryMenu;

    public PlayerFlexibleNpcInteractGlossaryEventListener(GlossaryMenu glossaryMenu) {
        this.glossaryMenu = glossaryMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.getBoolean(METADATA_KEY)) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        glossaryMenu.open(simulatorPlayer);
    }

}