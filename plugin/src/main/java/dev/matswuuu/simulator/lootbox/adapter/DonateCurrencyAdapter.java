package dev.matswuuu.simulator.lootbox.adapter;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import ru.cristalix.core.invoice.BalanceData;

import java.util.concurrent.CompletableFuture;

public class DonateCurrencyAdapter implements LootBoxCurrencyAdapter {

    private final DonateService donateService;

    public DonateCurrencyAdapter(DonateService donateService) {
        this.donateService = donateService;
    }

    @Override
    public String getCurrency() {
        return DonateService.DONATE_KEY;
    }

    @Override
    public CompletableFuture<BigNumber> getBalance(SimulatorPlayer simulatorPlayer) {
        return donateService.getBalance(simulatorPlayer)
                .thenApply(balanceData -> new BigNumber(balanceData.getCrystals() + balanceData.getCoins()));
    }

    @Override
    public double getDiscount(SimulatorPlayer simulatorPlayer) {
        return donateService.getDiscount(simulatorPlayer);
    }

    @Override
    public String getEmoji() {
        return "\uE03A";
    }

}
