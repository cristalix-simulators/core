package dev.matswuuu.simulator.lootbox.listener;

import dev.matswuuu.simulator.lootbox.LootBoxMenu;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class PlayerInteractLootBoxEventListener implements Listener {

    private final LootBoxService lootBoxService;
    private final LootBoxMenu lootBoxMenu;

    public PlayerInteractLootBoxEventListener(LootBoxService lootBoxService,
                                              LootBoxMenu lootBoxMenu) {
        this.lootBoxService = lootBoxService;
        this.lootBoxMenu = lootBoxMenu;
    }

    @EventHandler
    public void onEvent(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Block block = event.getClickedBlock();
        lootBoxService.getLootBox(block)
                .ifPresent(lootBox -> lootBoxMenu.open(simulatorPlayer, lootBox));
    }

}
