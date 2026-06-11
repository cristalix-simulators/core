package dev.matswuuu.simulator.player;

import com.mojang.authlib.GameProfile;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.player.inventory.OpenPlayerInventoryPayload;
import dev.xdark.clientapi.event.gui.ScreenDisplay;
import dev.xdark.clientapi.gui.ingame.InventorySurvivalScreen;
import dev.xdark.clientapi.inventory.Inventory;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.util.EntityUtil;
import lombok.Getter;

import java.util.UUID;

public class InventoryMenuManager implements Bean {

    @Getter
    private final InventoryMenu inventoryMenu = new InventoryMenu();

    @Override
    public void init() {
        Enginex.registerEvent(ScreenDisplay.class, event -> {
            if (!Enginex.getPlayer().isCreative() && event.getScreen() instanceof InventorySurvivalScreen) {
                event.setCancelled(true);
            }
        });

        MessageService.registerListener(
                OpenPlayerInventoryPayload.class, "sim:open-inv",
                payload -> {
                    UUID playerId = payload.getPlayerId();
                    String playerName = payload.getPlayerName();
                    GameProfile gameProfile = EntityUtil.createFakeGameProfile(payload.getSkinTextures(), playerId);
                    if (Enginex.getCurrentScreen() instanceof InventoryMenu) {
                        InventoryMenu inventoryMenu = (InventoryMenu) Enginex.getCurrentScreen();
                        inventoryMenu.setPlayer(playerId, playerName, gameProfile);
                    } else {
                        open(playerId, playerName, gameProfile);
                    }
                }
        );
    }

    public void open(UUID playerId,
                     String playerName,
                     GameProfile gameProfile) {
        inventoryMenu.setPlayer(playerId, playerName, gameProfile);
        inventoryMenu.open();
    }

    public void open(UUID playerId) {
        inventoryMenu.open();
        Enginex.getChat().sendChatMessage("/inventory " + playerId);
    }

}
