package dev.matswuuu.simulator.donate.listener;

import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractDonateEventListener implements Listener {

    private static final String METADATA_KEY = "donate-menu";

    private final IDonateMenuModule donateMenu;

    public PlayerFlexibleNpcInteractDonateEventListener(IDonateMenuModule donateMenu) {
        this.donateMenu = donateMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.getBoolean(METADATA_KEY)) return;

        donateMenu.open(event.getPlayer());
    }

}
