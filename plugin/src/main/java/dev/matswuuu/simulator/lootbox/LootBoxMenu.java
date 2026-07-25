package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.lootbox.adapter.LootBoxCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.lootbox.payload.OpenLootBoxMenuPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class LootBoxMenu {

    private final LootBoxService lootBoxService;
    private final MessageService messageService;

    public LootBoxMenu(LootBoxService lootBoxService,
                       MessageService messageService) {
        this.lootBoxService = lootBoxService;
        this.messageService = messageService;
    }

    private Set<SpeedRollOption.RollSpeed> getAvailableSpeeds(SimulatorPlayer simulatorPlayer) {
        Map<String, Integer> purchasedDonate = simulatorPlayer.getPurchasedDonate();
        Set<SpeedRollOption.RollSpeed> speeds = new HashSet<>();
        speeds.add(SpeedRollOption.RollSpeed.DEFAULT);
        if (purchasedDonate.containsKey(LootBoxConfig.FAST_OPEN_ID)) {
            speeds.add(SpeedRollOption.RollSpeed.FAST);
        }
        if (purchasedDonate.containsKey(LootBoxConfig.AUTO_OPEN_ID)) {
            speeds.add(SpeedRollOption.RollSpeed.AUTO);
        }
        return speeds;
    }

    private Set<Integer> getAvailableCounts(SimulatorPlayer simulatorPlayer) {
        Map<String, Integer> purchasedDonate = simulatorPlayer.getPurchasedDonate();
        Set<Integer> counts = new HashSet<>();
        counts.add(1);
        if (purchasedDonate.containsKey(LootBoxConfig.FAST_OPEN_ID)) {
            counts.add(3);
        }
        if (purchasedDonate.containsKey(LootBoxConfig.AUTO_OPEN_ID)) {
            counts.add(5);
        }
        return counts;
    }

    private PlayerLootBoxData getPlayerData(SimulatorPlayer simulatorPlayer, LootBox lootBox) {
        PlayerLootBoxStore lootBoxStore = simulatorPlayer.getLootBoxStore();
        String lootBoxId = lootBox.getId();
        LootBoxCurrencyAdapter currencyAdapter = lootBoxService.requireCurrencyAdapter(lootBox.getCurrency());

        PlayerLootBoxData playerData = new PlayerLootBoxData();
        playerData.setAvailableSpeeds(getAvailableSpeeds(simulatorPlayer));
        playerData.setAvailableCounts(getAvailableCounts(simulatorPlayer));
        playerData.setDroppedRewards(lootBoxStore.getDroppedRewards(lootBoxId));
        playerData.setBannedRewards(lootBoxStore.getBannedRewards(lootBoxId));
        currencyAdapter.getBalance(simulatorPlayer).thenAccept(playerData::setBalance);
        playerData.setDiscount(currencyAdapter.getDiscount(simulatorPlayer));
        return playerData;
    }

    public void open(SimulatorPlayer simulatorPlayer, LootBox lootBox) {
        PlayerLootBoxData playerData = getPlayerData(simulatorPlayer, lootBox);
        var payload = new OpenLootBoxMenuPayload(lootBox, playerData);
        messageService.send(simulatorPlayer.getPlayer(), "sim:lb-open-menu", payload);
    }

}
