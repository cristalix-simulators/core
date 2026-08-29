package dev.matswuuu.simulator.player;

import com.mojang.authlib.GameProfile;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.player.inventory.OpenPlayerInventoryPayload;
import dev.xdark.clientapi.event.gui.ScreenDisplay;
import dev.xdark.clientapi.gui.ingame.InventorySurvivalScreen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.util.EntityUtil;
import lombok.Getter;

import java.util.Collection;
import java.util.Set;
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
                    Collection<Perk> perks = payload.getPerks();

                    inventoryMenu.setPlayer(playerId, playerName, gameProfile, perks);

                    if (!(Enginex.getCurrentScreen() instanceof InventoryMenu)) {
                        inventoryMenu.open();
                    }
                }
        );
    }

    public void open(UUID playerId) {
        inventoryMenu.open();
        Enginex.getChat().sendChatMessage("/inventory " + playerId);
    }

}
