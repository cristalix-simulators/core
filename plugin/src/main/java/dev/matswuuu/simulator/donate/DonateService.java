package dev.matswuuu.simulator.donate;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.donate.persistence.DonatePaymentMethod;
import dev.matswuuu.simulator.donate.persistence.DonateTransactionDocument;
import dev.matswuuu.simulator.donate.persistence.DonateTransactionStatus;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.NumberUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.entity.Player;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.invoice.*;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.realm.RealmInfo;

import java.lang.reflect.InvocationTargetException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Slf4j
public class DonateService {

    public static final String DONATE_KEY = "donate";
    private static final InvoiceResult BYPASS_RESULT;

    private final Set<DonateProcessor<?, ?>> donateProcessors = new HashSet<>();
    private final Set<DonateProductProperties> runtimeProducts = new HashSet<>();
    private final Cache<String, PurchaseData<?>> purchaseInProgress = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    private final IInvoiceService invoiceService;
    private final ICouponsService couponsService;
    private final ConfigSupplier<DonateConfig> donateConfig;
    private final DonateTransactionService transactionService;
    private final IRealmService realmService;

    static {
        BYPASS_RESULT = createInvoiceResult(null);
    }

    private static TransactionResult createTransactionResult() {
        try {
            var transactionResultConstructor = TransactionResult.class.getDeclaredConstructor(
                    int.class,
                    int.class,
                    int.class,
                    int.class,
                    int.class,
                    int.class
            );
            transactionResultConstructor.setAccessible(true);
            return transactionResultConstructor.newInstance(0, 0, 0, 0, 0, 0);
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private static InvoiceResult createInvoiceResult(String errorMessage) {
        try {
            var invoiceResultConstructor = InvoiceResult.class.getDeclaredConstructor(
                    String.class,
                    BalanceData.class,
                    TransactionResult.class
            );
            invoiceResultConstructor.setAccessible(true);
            return invoiceResultConstructor.newInstance(errorMessage, new BalanceData(0, 0), createTransactionResult());
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public DonateService(IInvoiceService invoiceService,
                         ICouponsService couponsService,
                         ConfigSupplier<DonateConfig> donateConfig,
                         DonateTransactionService transactionService,
                         IRealmService realmService) {
        this.invoiceService = invoiceService;
        this.couponsService = couponsService;
        this.donateConfig = donateConfig;
        this.transactionService = transactionService;
        this.realmService = realmService;
    }

    private RealmId getCurrentRealmId() {
        RealmInfo realmInfo = realmService.getCurrentRealmInfo();
        return realmInfo == null ? null : realmInfo.getRealmId();
    }

    private static String getProgressId(SimulatorPlayer simulatorPlayer,
                                        PurchaseData<?> purchaseData) {
        return simulatorPlayer.getId() + "-" + purchaseData.id();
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

    /**
     * The amount a product costs this player, which is what the invoice bills and what every client
     * screen quotes.
     *
     * <p>Delegated to {@link NumberUtils#getDiscountedPrice(int, double)} rather than computed here.
     * The two are not interchangeable: this used to read {@code price - (int) (price * discount)},
     * which truncates the <em>discount</em> instead of the result, so it rounded the discount down and
     * the price up — a 199 crystal product at 10% off quoted 179 on screen and billed 180. The client
     * cannot be made to quote that, and it should not have to: the client runs the very same helper
     * this now runs, so the menu, the donation modal and the invoice all read one formula.
     */
    public int getPrice(SimulatorPlayer simulatorPlayer, int price) {
        return NumberUtils.getDiscountedPrice(price, getDiscount(simulatorPlayer));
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
                    copy.setCoins(balanceData.getCoins() + fakeBalance.getOrDefault("coins", 0));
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
        if (isLimitReached(simulatorPlayer, purchaseData.id())) {
            return CompletableFuture.completedFuture(createInvoiceResult(SimulatorI18n.of(SimulatorI18n.DONATE_LIMIT_REACHED)));
        }

        DonateProcessor processor = getDonateProcessor(simulatorPlayer, purchaseData);
        PurchaseStatus purchaseStatus = processor.canPurchase(simulatorPlayer, purchaseData);
        if (!purchaseStatus.allow()) {
            String errorMessage = purchaseStatus.errorMessage() != null
                    ? purchaseStatus.errorMessage()
                    : SimulatorI18n.of(SimulatorI18n.DONATE_UNAVAILABLE);
            NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_PURCHASE_FAILED, errorMessage);
            log.warn("Donate purchase denied. playerId={}, purchaseData={}, errorMessage={}",
                    simulatorPlayer.getId(), purchaseData, errorMessage);
            return CompletableFuture.completedFuture(createInvoiceResult(errorMessage));
        }

        if (!SimulatorPlugin.PROFILE.equals("prod")) {
            processPurchase(simulatorPlayer, purchaseData);
            return CompletableFuture.completedFuture(BYPASS_RESULT);
        }

        Player player = simulatorPlayer.getPlayer();
        if (player.hasPermission("simulator.donate.free-donate")) {
            processPurchase(simulatorPlayer, purchaseData);
            return CompletableFuture.completedFuture(BYPASS_RESULT);
        }

        String progressId = getProgressId(simulatorPlayer, purchaseData);
        purchaseInProgress.put(progressId, purchaseData);

        UUID playerId = simulatorPlayer.getId();
        double discount = getDiscount(simulatorPlayer);
        return invoiceService.bill(playerId, purchaseData.invoice())
                .whenCompleteAsync((result, e) -> {
                    if (e != null) {
                        purchaseInProgress.invalidate(progressId);
                        NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_PURCHASE_UNEXPECTED_ERROR);
                        log.error("Failed to proceed donate purchase. PlayerId={}, purchaseData={}", playerId, purchaseData, e);
                        return;
                    }

                    if (result.isSuccess()) {
                        try {
                            processPurchase(simulatorPlayer, purchaseData);
                        } catch (RuntimeException processException) {
                            log.error("Failed to grant paid donate purchase. playerId={}, purchaseData={}",
                                    playerId, purchaseData, processException);
                            saveTransaction(playerId, purchaseData, discount, result, processException);
                            throw processException;
                        }
                        saveTransaction(playerId, purchaseData, discount, result, null);
                    } else {
                        purchaseInProgress.invalidate(progressId);
                        String errorMessage = result.getErrorMessage();
                        NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_PURCHASE_FAILED, errorMessage);
                        log.warn("Donate purchase declined. playerId={}, purchaseData={}, result={}", playerId, purchaseData, result);
                    }
                }, MinecraftServer.SERVER::postToMainThread);
    }

    private void saveTransaction(UUID playerId,
                                 PurchaseData<?> purchaseData,
                                 double discount,
                                 InvoiceResult result,
                                 Throwable error) {
        TransactionResult transactionResult = result.getTransactionResult();

        DonateTransactionDocument transaction = new DonateTransactionDocument();
        transaction.setPlayerId(playerId);
        transaction.setRealmId(getCurrentRealmId());
        transaction.setSeason(donateConfig.get().getSeason());
        transaction.setProductId(purchaseData.id());
        transaction.setQuantity(purchaseData.count());
        transaction.setPrice(purchaseData.invoice().getPrice());
        transaction.setDiscount(discount);
        transaction.setPaymentMethod(DonatePaymentMethod.of(transactionResult));
        if (transactionResult != null) {
            transaction.setCrystalsCost(transactionResult.getCrystalsCost());
            transaction.setCoinsCost(transactionResult.getBonusesCost());
            transaction.setVisualCoinsCost(transactionResult.getVisualCoinsCost());
        }
        transaction.setDate(Instant.now());
        transaction.setStatus(error == null ? DonateTransactionStatus.SUCCESS : DonateTransactionStatus.INTERNAL_ERROR);
        if (error != null) {
            transaction.setErrorMessage(error.toString());
        }

        transactionService.save(transaction);
    }

    /**
     * Grants a donate product for free, as if it had been bought, without billing, a transaction
     * record or the purchase notification.
     *
     * <p>The product is recorded in {@code purchasedDonate}, which is persisted with the player, so
     * everything that reads ownership from there (perks, loot box options, ...) keeps working after a
     * relogin. A product whose purchase limit is already reached is not granted again.
     *
     * @return true if the product was granted
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public boolean grant(SimulatorPlayer simulatorPlayer, String id, int count) {
        if (isLimitReached(simulatorPlayer, id)) {
            log.info("Donate grant skipped, limit reached. playerId={}, id={}", simulatorPlayer.getId(), id);
            return false;
        }

        PurchaseData<?> purchaseData = new PurchaseData<>(id, count, null);
        DonateProcessor processor = getDonateProcessor(simulatorPlayer, purchaseData);

        simulatorPlayer.getPurchasedDonate().merge(id, count, Integer::sum);
        processor.process(simulatorPlayer, purchaseData);

        log.info("Granted donate. playerId={}, id={}, count={}", simulatorPlayer.getId(), id, count);
        return true;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void processPurchase(SimulatorPlayer simulatorPlayer, PurchaseData purchaseData) {
        log.info("Processing purchase. playerId={}, purchaseData={}", simulatorPlayer.getId(), purchaseData);

        String progressId = getProgressId(simulatorPlayer, purchaseData);

        DonateProcessor processor;
        try {
            processor = getDonateProcessor(simulatorPlayer, purchaseData);
        } catch (Exception e) {
            purchaseInProgress.invalidate(progressId);
            NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_GRANT_FAILED);
            throw e;
        }

        simulatorPlayer.getPurchasedDonate().merge(purchaseData.id(), purchaseData.count(), Integer::sum);
        processor.process(simulatorPlayer, purchaseData);

        purchaseInProgress.invalidate(progressId);

        NotificationService.success(simulatorPlayer, SimulatorI18n.DONATE_PURCHASE_SUCCESS);
        log.info("Succeed purchase. playerId={}, purchaseData={}", simulatorPlayer.getId(), purchaseData);
    }

}
