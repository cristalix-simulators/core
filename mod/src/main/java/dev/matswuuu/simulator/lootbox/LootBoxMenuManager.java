package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.lootbox.payload.OpenLootBoxMenuPayload;
import lombok.Getter;

public class LootBoxMenuManager implements Bean {

    @Getter
    private final LootBoxMenu menu = new LootBoxMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenLootBoxMenuPayload.class, "sim:lb-open-menu",
                payload -> menu.updateLootBox(payload.getLootBox(), payload.getPlayerData())
        );
    }

}
