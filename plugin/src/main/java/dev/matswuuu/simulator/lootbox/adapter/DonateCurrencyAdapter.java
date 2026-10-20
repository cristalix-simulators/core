package dev.matswuuu.simulator.lootbox.adapter;

import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.UnboxResult;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import ru.cristalix.core.invoice.TransactionCategory;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class DonateCurrencyAdapter implements LootBoxCurrencyAdapter {

    private final DonateService donateService;

    public DonateCurrencyAdapter(DonateService donateService) {
        this.donateService = donateService;
    }

    @Override
    public void onLootBoxAdded(LootBox lootBox) {
        var price = lootBox.getPrice().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().toInt()));

        DonateProductProperties donateProduct = new DonateProductProperties();
        donateProduct.setId(lootBox.getDonateProductId());
        donateProduct.setPrice(price);
        donateProduct.setCategory(TransactionCategory.LOOT_BOX);
        donateProduct.setAllowBonuses(true);
        donateProduct.setHumanDescription(SimulatorI18n.of(SimulatorI18n.LOOTBOX_CASE_DESCRIPTION, lootBox.getSettings().getTitle()));
        donateProduct.setLimit(-1);
        donateService.registerProduct(donateProduct);
    }

    @Override
    public void onLootBoxRemoved(LootBox lootBox) {
        donateService.unregisterProduct(lootBox.getDonateProductId());
    }

    @Override
    public String getCurrency() {
        return DonateService.DONATE_KEY;
    }

    @Override
    public String getEmoji() {
        return "\uE03A";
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
    public CompletableFuture<UnboxResult> deduct(SimulatorPlayer simulatorPlayer,
                                                 LootBox lootBox,
                                                 int rollsCount) {
        return donateService.proceedPurchase(simulatorPlayer, lootBox.getDonateProductId(), rollsCount)
                .thenApply(result -> new UnboxResult(result.getErrorMessage()));
    }

}
