package dev.matswuuu.simulator.lootbox.adapter;

import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.UnboxResult;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.concurrent.CompletableFuture;

public interface LootBoxCurrencyAdapter {

    default void onLootBoxAdded(LootBox lootBox) {

    }

    default void onLootBoxRemoved(LootBox lootBox) {

    }

    String getCurrency();

    String getEmoji();

    CompletableFuture<BigNumber> getBalance(SimulatorPlayer simulatorPlayer);

    double getDiscount(SimulatorPlayer simulatorPlayer);

    CompletableFuture<UnboxResult> deduct(SimulatorPlayer simulatorPlayer,
                                          LootBox lootBox,
                                          int rollsCount);

}
