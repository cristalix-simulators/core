package dev.matswuuu.simulator.shop.listener;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.shop.ShopMenu;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractShopEventListener implements Listener {

    private final ShopMenu shopMenu;

    public PlayerFlexibleNpcInteractShopEventListener(ShopMenu shopMenu) {
        this.shopMenu = shopMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.hasMetadata("shop")) return;

        String shopId = npc.getMetadata("shop");
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        shopMenu.open(simulatorPlayer, shopId);
    }

}
