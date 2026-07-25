package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.lootbox.adapter.LootBoxCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.lootbox.payload.OpenLootBoxMenuPayload;
import dev.matswuuu.simulator.lootbox.payload.RollLootBoxPayload;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class LootBoxMenu {

    private final LootBoxService lootBoxService;
    private final MessageService messageService;

    public LootBoxMenu(LootBoxService lootBoxService,
                       MessageService messageService) {
        this.lootBoxService = lootBoxService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer, LootBox lootBox) {
        lootBoxService.getPlayerData(simulatorPlayer, lootBox)
                .thenAccept(playerData -> {
                    var payload = new OpenLootBoxMenuPayload(lootBox, playerData);
                    messageService.send(simulatorPlayer.getPlayer(), "sim:lb-open-menu", payload);
                })
                .exceptionally(e -> {
                    log.error("Unexpected error", e);
                    return null;
                });
    }

}
