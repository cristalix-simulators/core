package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.invoice.IInvoiceService;
import ru.cristalix.core.invoice.Invoice;
import ru.cristalix.core.invoice.InvoiceResult;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class DonateService {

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

    private DonateProductProperties requireProduct(String id) {
        return donateConfig.get().getProducts().stream()
                .filter(product -> product.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Product not found: " + id));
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
        double discount = getDiscount(simulatorPlayer);
        int price = getOriginalPrice(id, count);
        return (int) (price * discount);
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer, String id, int count) {
        Invoice invoice = createInvoice(simulatorPlayer, id, count);
        return proceedPurchase(simulatorPlayer, invoice);
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer, Invoice invoice) {
        // todo: add check for free donate permission
        UUID playerId = simulatorPlayer.getId();
        return invoiceService.bill(playerId, invoice)
                .whenComplete((_, error) -> {
                    if (error != null) {
                        log.error("Failed to proceed donate purchase. PlayerId={}, invoice={}", playerId, invoice, error);
                    }
                });
    }

}
