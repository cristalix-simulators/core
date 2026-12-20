package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.menu.donate.data.BalanceData;
import dev.matswuuu.wada.menu.donate.data.Currency;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.invoice.IInvoiceService;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

public class SimulatorBalanceProvider implements Function<UUID, CompletableFuture<BalanceData>> {

    private final DonateService donateService;
    private final IInvoiceService invoiceService;

    public SimulatorBalanceProvider(DonateService donateService,
                                    IInvoiceService invoiceService) {
        this.donateService = donateService;
        this.invoiceService = invoiceService;
    }

    @Override
    public CompletableFuture<BalanceData> apply(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Set<String> purchasedItems = simulatorPlayer.getPurchasedDonate().keySet().stream()
                .filter(productId -> donateService.isLimitReached(simulatorPlayer, productId))
                .collect(Collectors.toCollection(HashSet::new));
        donateService.getConfiguredBundleIds().stream()
                .filter(id -> donateService.isBundleFullyPurchased(simulatorPlayer, id))
                .forEach(purchasedItems::add);
        Set<String> unavailableItems = donateService.getConfiguredBundleIds().stream()
                .filter(id -> !purchasedItems.contains(id))
                .filter(id -> !donateService.getBundlePurchaseStatus(simulatorPlayer, id).allow())
                .collect(Collectors.toSet());
        Map<String, Integer> fakeBalance = simulatorPlayer.getFakeBalance();

        BalanceData balanceData = new BalanceData()
                .setPurchasedItems(purchasedItems)
                .setUnavailableItems(unavailableItems);

        if (fakeBalance.isEmpty()) {
            return invoiceService.getBalanceData(playerId)
                    .thenApply(balance -> {
                        balanceData.setBalance(Currency.CRYSTALS.getKey(), balance.getCrystals());
                        balanceData.setBalance(Currency.COINS.getKey(), balance.getCoins());
                        return balanceData;
                    });
        } else {
            fakeBalance.forEach(balanceData::setBalance);
            return CompletableFuture.completedFuture(balanceData);
        }
    }

}
