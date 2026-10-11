package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.lootbox.payload.OpenLootBoxMenuPayload;

public class LootBoxMenuManager implements Bean {

    private final LootBoxMenu menu = new LootBoxMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenLootBoxMenuPayload.class, "sim:lb-open-menu",
                payload -> menu.updateLootBox(payload.getLootBox(), payload.getPlayerData())
        );
    }

}
