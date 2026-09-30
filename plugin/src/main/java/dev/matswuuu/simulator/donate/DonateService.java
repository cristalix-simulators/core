package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.invoice.*;

import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@Slf4j
public class DonateService {

    public static final String DONATE_KEY = "donate";
    private static final InvoiceResult BYPASS_RESULT;

    private final Set<DonateProcessor<?, ?>> donateProcessors = new HashSet<>();
    private final Set<DonateProductProperties> runtimeProducts = new HashSet<>();

    private final IInvoiceService invoiceService;
    private final ICouponsService couponsService;
    private final ConfigSupplier<DonateConfig> donateConfig;

    static {
        BYPASS_RESULT = createInvoiceResult(null);
    }

    private static TransactionResult createTransactionResult() {
        try {
            var transactionResultConstructor = TransactionResult.class.getDeclaredConstructor(int.class, int.class, int.class, int.class, int.class, int.class);
            transactionResultConstructor.setAccessible(true);
            return transactionResultConstructor.newInstance(0, 0, 0, 0, 0, 0);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private static InvoiceResult createInvoiceResult(String errorMessage) {
        try {
            var invoiceResultConstructor = InvoiceResult.class.getDeclaredConstructor(String.class, BalanceData.class, TransactionResult.class);
            invoiceResultConstructor.setAccessible(true);
            return invoiceResultConstructor.newInstance(errorMessage, new BalanceData(0, 0), createTransactionResult());
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public DonateService(IInvoiceService invoiceService,
                         ICouponsService couponsService,
                         ConfigSupplier<DonateConfig> donateConfig) {
        this.invoiceService = invoiceService;
        this.couponsService = couponsService;
        this.donateConfig = donateConfig;
    }

    public void registerProcessor(DonateProcessor<?, ?> processor) {
        donateProcessors.add(processor);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public DonateProcessor getDonateProcessor(SimulatorPlayer simulatorPlayer, PurchaseData purchaseData) {
        return donateProcessors.stream()
                .filter(processor -> ((DonateProcessor) processor).supports(simulatorPlayer, purchaseData))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No donate processor found for %s".formatted(purchaseData)));
    }

    public Optional<DonateProductProperties> getProduct(String id) {
        return Stream.concat(donateConfig.get().getProducts().stream(), runtimeProducts.stream())
                .filter(product -> product.getId().equals(id))
                .findFirst();
    }

    public List<String> getProductIds() {
        return Stream.concat(
               donateConfig.get().getProducts().stream(), runtimeProducts.stream())
                .map(DonateProductProperties::getId)
                .distinct()
                .sorted()
                .toList();
    }

    public DonateProductProperties requireProduct(String id) {
        return getProduct(id).orElseThrow(() -> new IllegalStateException("Product not found: %s".formatted(id)));
    }

    public void registerProduct(DonateProductProperties donateProduct) {
        getProduct(donateProduct.getId()).ifPresent(_ -> {
            throw new IllegalStateException("Duplicate donate product: %s".formatted(donateProduct.getId()));
        });
        runtimeProducts.add(donateProduct);
        log.info("Registered runtime-generated donate product: {}", donateProduct);
    }

    public void unregisterProduct(String id) {
        getProduct(id).ifPresent(runtimeProducts::remove);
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

    public boolean isLimitReached(SimulatorPlayer simulatorPlayer, String id) {
        int boughtQuantity = simulatorPlayer.getPurchasedDonate().getOrDefault(id, 0);
        return getProduct(id)
                .map(product -> product.getLimit() > 0 && boughtQuantity >= product.getLimit())
                .orElse(false);
    }

    public CompletableFuture<BalanceData> getBalance(SimulatorPlayer simulatorPlayer) {
        return invoiceService.getBalanceData(simulatorPlayer.getId())
                .thenApply(balanceData -> {
                    BalanceData copy = new BalanceData(balanceData.getBalanceId(), balanceData.getTotalCrystals());
                    Map<String, Integer> fakeBalance = simulatorPlayer.getFakeBalance();
                    copy.setCrystals(balanceData.getCrystals() + fakeBalance.getOrDefault("crystals", 0));
                    copy.setCoins(balanceData.getCrystals() + fakeBalance.getOrDefault("coins", 0));
                    copy.setVisualCoins(balanceData.getVisualCoins() + fakeBalance.getOrDefault("visualCoins", 0));
                    return copy;
                });
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer,
                                                            String id,
                                                            int count) {
        return proceedPurchase(simulatorPlayer, id, count, null);
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer,
                                                            String id,
                                                            int count,
                                                            Object data) {
        Invoice invoice = createInvoice(simulatorPlayer, id, count);
        PurchaseData<?> purchaseData = new PurchaseData<>(id, count, invoice, data);
        return proceedPurchase(simulatorPlayer, purchaseData);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer,
                                                            PurchaseData<?> purchaseData) {
        DonateProcessor processor = getDonateProcessor(simulatorPlayer, purchaseData);
        PurchaseStatus purchaseStatus = processor.canPurchase(simulatorPlayer, purchaseData);
        if (!purchaseStatus.allow()) {
            String errorMessage = purchaseStatus.errorMessage() != null
                    ? purchaseStatus.errorMessage()
                    : "Товар недоступен";
            NotificationService.fail(simulatorPlayer, "§cНе удалось совершить покупку: %s", errorMessage);
            log.warn("Donate purchase denied. playerId={}, purchaseData={}, errorMessage={}",
                    simulatorPlayer.getId(), purchaseData, errorMessage);
            return CompletableFuture.completedFuture(createInvoiceResult(errorMessage));
        }

        Player player = simulatorPlayer.getPlayer();
        if (player.hasPermission("simulator.donate.free-donate")) {
            processPurchase(simulatorPlayer, purchaseData);
            return CompletableFuture.completedFuture(BYPASS_RESULT);
        }

        UUID playerId = simulatorPlayer.getId();
        return invoiceService.bill(playerId, purchaseData.invoice())
                .whenComplete((result, e) -> {
                    if (e != null) {
                        log.error("Failed to proceed donate purchase. PlayerId={}, purchaseData={}", playerId, purchaseData, e);
                        NotificationService.fail(simulatorPlayer, "§cНе удалось совершить покупку: произошла непредвиденная ошибка");
                        return;
                    }

                    if (result.isSuccess()) {
                        processPurchase(simulatorPlayer, purchaseData);
                    } else {
                        String errorMessage = result.getErrorMessage();
                        NotificationService.fail(simulatorPlayer, "§cНе удалось совершить покупку: %s", errorMessage);
                        log.warn("Donate purchase declined. playerId={}, purchaseData={}, result={}", playerId, purchaseData, result);
                    }
                });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void processPurchase(SimulatorPlayer simulatorPlayer, PurchaseData purchaseData) {
        log.info("Processing purchase. playerId={}, purchaseData={}", simulatorPlayer.getId(), purchaseData);

        DonateProcessor processor;
        try {
            processor = getDonateProcessor(simulatorPlayer, purchaseData);
        } catch (Exception e) {
            NotificationService.fail(simulatorPlayer, "§cНе удалось выдать товар, обратитесь в тех. поддержку");
            throw e;
        }

        simulatorPlayer.getPurchasedDonate().merge(purchaseData.id(), purchaseData.count(), Integer::sum);
        processor.process(simulatorPlayer, purchaseData);
        NotificationService.success(simulatorPlayer, "§aПокупка прошла успешна!");
        log.info("Succeed purchase. playerId={}, purchaseData={}", simulatorPlayer.getId(), purchaseData);
    }

}
