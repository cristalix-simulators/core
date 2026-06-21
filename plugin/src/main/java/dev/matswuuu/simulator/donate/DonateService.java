package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.invoice.IInvoiceService;
import ru.cristalix.core.invoice.Invoice;
import ru.cristalix.core.invoice.InvoiceResult;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class DonateService {

    private final Set<DonateProcessor<?>> donateProcessors = new HashSet<>();
    private final IInvoiceService invoiceService;
    private final ICouponsService couponsService;
    private final ConfigSupplier<DonateConfig> donateConfig;

    public DonateService(IInvoiceService invoiceService,
                         ICouponsService couponsService,
                         ConfigSupplier<DonateConfig> donateConfig) {
        this.invoiceService = invoiceService;
        this.couponsService = couponsService;
        this.donateConfig = donateConfig;
    }

    public void registerProcessor(DonateProcessor<?> processor) {
        donateProcessors.add(processor);
    }

    public DonateProductProperties requireProduct(String id) {
        return donateConfig.get().getProducts().stream()
                .filter(product -> product.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Product not found: %s".formatted(id)));
    }

    private Invoice createInvoice(SimulatorPlayer simulatorPlayer, String id, int count) {
        DonateProductProperties product = requireProduct(id);
        int price = getPrice(simulatorPlayer, id, count);
        return Invoice.builder()
                .price(price)
                .category(product.getCategory())
                .allowBonuses(product.isAllowBonuses())
                .description(product.getDescription(count))
                .humanDescription(product.getHumanDescription(count))
                .build();
    }

    public double getDiscount(SimulatorPlayer simulatorPlayer) {
        double discount = couponsService.getDiscount(simulatorPlayer.getId()) / 100D;
        return discount + donateConfig.get().getGlobalDiscount();
    }

    public int getOriginalPrice(String id, int count) {
        return requireProduct(id).getPrice(count);
    }

    public int getPrice(SimulatorPlayer simulatorPlayer, String id, int count) {
        int price = getOriginalPrice(id, count);
        return getPrice(simulatorPlayer, price);
    }

    public int getPrice(SimulatorPlayer simulatorPlayer, int price) {
        double discount = getDiscount(simulatorPlayer);
        return price - (int) (price * discount);
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer,
                                                            String id,
                                                            int count) {
        Invoice invoice = createInvoice(simulatorPlayer, id, count);
        PurchaseData purchaseData = new PurchaseData(id, count, invoice);
        return proceedPurchase(simulatorPlayer, purchaseData);
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer,
                                                            PurchaseData purchaseData) {
        // todo: add check for free donate permission
        UUID playerId = simulatorPlayer.getId();

        Player player = simulatorPlayer.getPlayer();
        if (player.hasPermission("simulator.donate.free-donate")) {
            processPurchase(simulatorPlayer, purchaseData);
            return CompletableFuture.completedFuture(null);
        }

        return invoiceService.bill(playerId, purchaseData.invoice())
                .whenComplete((_, error) -> {
                    if (error != null) {
                        log.error("Failed to proceed donate purchase. PlayerId={}, purchaseData={}", playerId, purchaseData, error);
                        return;
                    }

                    processPurchase(simulatorPlayer, purchaseData);
                });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void processPurchase(SimulatorPlayer simulatorPlayer, PurchaseData purchaseData) {
        for (DonateProcessor processor : donateProcessors) {
            if (processor.process(simulatorPlayer, purchaseData)) {
                simulatorPlayer.getPurchasedDonate().merge(purchaseData.id(), purchaseData.count(), Integer::sum);
                return;
            }
        }

        throw new IllegalStateException("Failed to proceed donate purchase");
    }

}
