package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.menu.donate.data.BalanceData;
import dev.matswuuu.wada.menu.donate.data.Currency;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.invoice.IInvoiceService;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class SimulatorBalanceProvider implements Function<UUID, CompletableFuture<BalanceData>> {

    private final IInvoiceService invoiceService;

    public SimulatorBalanceProvider(IInvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @Override
    public CompletableFuture<BalanceData> apply(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Map<String, Integer> purchasedItems = simulatorPlayer.getPurchasedDonate();
        Map<String, Integer> fakeBalance = simulatorPlayer.getFakeBalance();

        BalanceData balanceData = new BalanceData()
                .setPurchasedItems(purchasedItems.keySet());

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
