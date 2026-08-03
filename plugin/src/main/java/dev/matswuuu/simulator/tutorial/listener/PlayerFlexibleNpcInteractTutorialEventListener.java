package dev.matswuuu.simulator.tutorial.listener;

import dev.matswuuu.wada.menu.tutorial.ITutorialMenuModule;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractTutorialEventListener implements Listener {

    private static final String METADATA_KEY = "tutorial-menu";

    private final ITutorialMenuModule tutorialMenu;

    public PlayerFlexibleNpcInteractTutorialEventListener(ITutorialMenuModule tutorialMenu) {
        this.tutorialMenu = tutorialMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.getBoolean(METADATA_KEY)) return;

        tutorialMenu.openArchive(event.getPlayer());
    }

}
