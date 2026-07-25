package dev.matswuuu.simulator.lootbox.adapter;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.concurrent.CompletableFuture;

public interface LootBoxCurrencyAdapter {

    String getCurrency();

    CompletableFuture<BigNumber> getBalance(SimulatorPlayer simulatorPlayer);

    double getDiscount(SimulatorPlayer simulatorPlayer);

    String getEmoji();

}
