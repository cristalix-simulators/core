package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.donate.config.DonateBundle;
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
import java.util.stream.Stream;

@Slf4j
public class DonateService {

    public static final String DONATE_KEY = "donate";
    private static final InvoiceResult BYPASS_RESULT;

    private final Set<DonateProcessor<?, ?>> donateProcessors = new HashSet<>();
    private final Set<DonateProductProperties> runtimeProducts = new HashSet<>();
    private final Map<UUID, Set<String>> pendingProducts = new HashMap<>();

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
        Invoice invoice;
        try {
            invoice = createInvoice(simulatorPlayer, id, count);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return rejectPurchase(simulatorPlayer, SimulatorI18n.DONATE_UNAVAILABLE);
        }
        return proceedPurchase(simulatorPlayer, new PurchaseData<>(id, count, invoice, data));
    }

    public List<String> getConfiguredBundleIds() {
        return donateConfig.get().getBundles().stream().map(bundle -> bundle.getId()).toList();
    }

    public Map<Integer, Integer> getBundleDiscountPercents(String id) {
        Map<String, Integer> products = donateConfig.get().getBundles().stream()
                .filter(bundle -> bundle.getId().equals(id))
                .findFirst()
                .map(DonateBundle::getProducts)
                .orElse(Map.of());
        if (products.isEmpty()) {
            return Map.of();
        }

        Map<Integer, Integer> discounts = new HashMap<>();
        requireProduct(id).getPrice().forEach((count, bundlePrice) -> {
            long separatePrice = products.entrySet().stream()
                    .mapToLong(entry -> getSeparatePrice(entry.getKey(), entry.getValue() * count))
                    .sum();
            int discount = (int) ((separatePrice - bundlePrice) * 100 / separatePrice);
            if (discount > 0) {
                discounts.put(count, discount);
            }
        });
        return discounts;
    }

    private long getSeparatePrice(String id, int count) {
        DonateProductProperties product = requireProduct(id);
        Integer packPrice = product.getPrice().get(count);
        return packPrice != null ? packPrice : (long) product.getPrice(1) * count;
    }

    public boolean isBundleFullyPurchased(SimulatorPlayer player, String id) {
        if (donateConfig.get().getBundles().stream().noneMatch(bundle -> bundle.getId().equals(id))) {
            return false;
        }
        try {
            List<PurchaseLine> products = planGrant(player, new PurchaseData<>(id, 1, null)).stream()
                    .filter(line -> !(line.processor() instanceof BundleDonateProcessor))
                    .toList();
            return !products.isEmpty() && products.stream()
                    .allMatch(line -> isLimitReached(player, line.data().id())
                            && player.getPurchasedDonate().getOrDefault(line.data().id(), 0) >= line.data().count());
        } catch (IllegalArgumentException | IllegalStateException | ArithmeticException e) {
            return false;
        }
    }

    public PurchaseStatus getBundlePurchaseStatus(SimulatorPlayer player, String id) {
        return getProduct(id)
                .flatMap(product -> product.getPrice().keySet().stream().min(Integer::compareTo))
                .map(count -> getBundlePurchaseStatus(player, id, count))
                .orElseGet(PurchaseStatus::allowed);
    }

    public PurchaseStatus getBundlePurchaseStatus(SimulatorPlayer player, String id, int count) {
        boolean bundle = donateConfig.get().getBundles().stream().anyMatch(entry -> entry.getId().equals(id));
        if (!bundle) {
            return PurchaseStatus.allowed();
        }
        try {
            return validatePlan(player, planPurchase(player, new PurchaseData<>(id, count, null)));
        } catch (IllegalArgumentException | IllegalStateException | ArithmeticException e) {
            log.warn("Invalid bundle quote. playerId={}, productId={}", player.getId(), id, e);
            return PurchaseStatus.denied(SimulatorI18n.DONATE_UNAVAILABLE);
        }
    }

    public CompletableFuture<InvoiceResult> proceedPurchase(SimulatorPlayer simulatorPlayer,
                                                            PurchaseData<?> purchaseData) {
        List<PurchaseLine> plan;
        try {
            plan = planPurchase(simulatorPlayer, purchaseData);
        } catch (IllegalArgumentException | IllegalStateException | ArithmeticException e) {
            log.warn("Invalid donate purchase. playerId={}, productId={}", simulatorPlayer.getId(), purchaseData.id(), e);
            return rejectPurchase(simulatorPlayer, SimulatorI18n.DONATE_UNAVAILABLE);
        }

        UUID playerId = simulatorPlayer.getId();
        PurchaseStatus status = reserveProducts(simulatorPlayer, plan);
        if (!status.allow()) {
            return rejectPurchase(simulatorPlayer, status.errorMessage());
        }

        try {
            Player player = simulatorPlayer.getPlayer();
            if (!SimulatorPlugin.PROFILE.equals("prod") || player.hasPermission("simulator.donate.free-donate")) {
                grantPurchase(simulatorPlayer, plan);
                releaseProducts(playerId, plan);
                return CompletableFuture.completedFuture(BYPASS_RESULT);
            }

            double discount = getDiscount(simulatorPlayer);
            return invoiceService.bill(playerId, purchaseData.invoice())
                    .handleAsync((result, error) -> {
                        try {
                            if (error != null) {
                                NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_PURCHASE_UNEXPECTED_ERROR);
                                log.error("Donate payment failed. playerId={}, purchaseData={}", playerId, purchaseData, error);
                                return createInvoiceResult(SimulatorI18n.of(SimulatorI18n.DONATE_PURCHASE_UNEXPECTED_ERROR));
                            }
                            if (result.isSuccess()) {
                                try {
                                    grantPurchase(simulatorPlayer, plan);
                                } catch (RuntimeException grantError) {
                                    log.error("Failed to grant paid donate purchase. playerId={}, purchaseData={}",
                                            playerId, purchaseData, grantError);
                                    saveTransaction(playerId, purchaseData, discount, result, grantError);
                                    NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_GRANT_FAILED);
                                    return createInvoiceResult(SimulatorI18n.of(SimulatorI18n.DONATE_GRANT_FAILED));
                                }
                                saveTransaction(playerId, purchaseData, discount, result, null);
                            } else {
                                NotificationService.fail(simulatorPlayer, SimulatorI18n.DONATE_PURCHASE_FAILED, result.getErrorMessage());
                                log.warn("Donate purchase declined. playerId={}, purchaseData={}, result={}", playerId, purchaseData, result);
                            }
                            return result;
                        } finally {
                            releaseProducts(playerId, plan);
                        }
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException e) {
            releaseProducts(playerId, plan);
            throw e;
        }
    }

    private CompletableFuture<InvoiceResult> rejectPurchase(SimulatorPlayer player, String reason) {
        String error = reason == null ? SimulatorI18n.of(SimulatorI18n.DONATE_UNAVAILABLE) : reason;
        NotificationService.fail(player, SimulatorI18n.DONATE_PURCHASE_FAILED, error);
        return CompletableFuture.completedFuture(createInvoiceResult(error));
    }

    private synchronized PurchaseStatus reserveProducts(SimulatorPlayer player, List<PurchaseLine> plan) {
        Set<String> pending = pendingProducts.getOrDefault(player.getId(), Set.of());
        if (plan.stream().anyMatch(line -> pending.contains(line.data().id()))) {
            return PurchaseStatus.denied(SimulatorI18n.DONATE_UNAVAILABLE);
        }

        PurchaseStatus status = validatePlan(player, plan);
        if (status.allow()) {
            Set<String> products = pendingProducts.computeIfAbsent(player.getId(), ignored -> new HashSet<>());
            plan.forEach(line -> products.add(line.data().id()));
        }
        return status;
    }

    private synchronized void releaseProducts(UUID playerId, List<PurchaseLine> plan) {
        Set<String> products = pendingProducts.get(playerId);
        if (products == null) {
            return;
        }
        plan.forEach(line -> products.remove(line.data().id()));
        if (products.isEmpty()) {
            pendingProducts.remove(playerId);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private PurchaseStatus validatePlan(SimulatorPlayer player, List<PurchaseLine> plan) {
        for (PurchaseLine line : plan) {
            PurchaseStatus status = ((DonateProcessor) line.processor()).canPurchase(player, line.data());
            if (!status.allow()) {
                return status;
            }

            int limit = requireProduct(line.data().id()).getLimit();
            int bought = player.getPurchasedDonate().getOrDefault(line.data().id(), 0);
            if (limit > 0 && (long) bought + line.data().count() > limit) {
                return PurchaseStatus.denied(SimulatorI18n.DONATE_LIMIT_REACHED);
            }
        }
        return PurchaseStatus.allowed();
    }

    private List<PurchaseLine> planPurchase(SimulatorPlayer player, PurchaseData<?> root) {
        requireProduct(root.id()).getPrice(root.count());
        return planGrant(player, root);
    }

    private List<PurchaseLine> planGrant(SimulatorPlayer player, PurchaseData<?> root) {
        Map<String, PurchaseLine> plan = new LinkedHashMap<>();
        expandPurchase(player, root, plan, new HashSet<>());
        return List.copyOf(plan.values());
    }

    private void expandPurchase(SimulatorPlayer player, PurchaseData<?> data, Map<String, PurchaseLine> plan,
                                Set<String> ancestors) {
        if (data.count() <= 0 || !ancestors.add(data.id())) {
            throw new IllegalArgumentException("Invalid donate bundle entry: " + data.id());
        }
        requireProduct(data.id());
        DonateProcessor<?, ?> processor = getDonateProcessor(player, data);
        PurchaseLine existing = plan.get(data.id());
        PurchaseData<?> combined = existing == null ? data : new PurchaseData<>(data.id(),
                Math.addExact(existing.data().count(), data.count()), data.invoice(), data.data());
        plan.put(data.id(), new PurchaseLine(combined, processor));

        if (processor instanceof BundleDonateProcessor bundle) {
            bundle.products(data.id()).forEach((id, count) -> expandPurchase(player,
                    new PurchaseData<>(id, Math.multiplyExact(data.count(), count), null), plan, ancestors));
        }
        ancestors.remove(data.id());
    }

    private record PurchaseLine(PurchaseData<?> data, DonateProcessor<?, ?> processor) {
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
     * Grants a configured product without billing, a transaction record or a purchase notification.
     * The grant observes the same ownership rules and product reservations as paid purchases.
     */
    public boolean grant(SimulatorPlayer player, String id, int count) {
        var data = new PurchaseData<>(id, count, null);
        List<PurchaseLine> plan = planGrant(player, data);
        PurchaseStatus status = reserveProducts(player, plan);
        if (!status.allow()) {
            log.info("Donate grant skipped. playerId={}, id={}, reason={}", player.getId(), id, status.errorMessage());
            return false;
        }

        try {
            applyPurchase(player, plan);
            log.info("Granted donate. playerId={}, id={}, count={}", player.getId(), id, count);
            return true;
        } finally {
            releaseProducts(player.getId(), plan);
        }
    }

    /** Grants a purchase whose payment has already been handled by the caller. */
    public void processPurchase(SimulatorPlayer player, PurchaseData<?> purchaseData) {
        grantPurchase(player, planPurchase(player, purchaseData));
    }

    private void grantPurchase(SimulatorPlayer player, List<PurchaseLine> plan) {
        applyPurchase(player, plan);
        NotificationService.success(player, SimulatorI18n.DONATE_PURCHASE_SUCCESS);
        log.info("Succeed purchase. playerId={}, purchaseData={}", player.getId(), plan.getFirst().data());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void applyPurchase(SimulatorPlayer player, List<PurchaseLine> plan) {
        for (PurchaseLine line : plan) {
            PurchaseData<?> data = line.data();
            player.getPurchasedDonate().merge(data.id(), data.count(), Integer::sum);
            if (!(line.processor() instanceof BundleDonateProcessor)) {
                ((DonateProcessor) line.processor()).process(player, data);
            }
        }
    }
}
