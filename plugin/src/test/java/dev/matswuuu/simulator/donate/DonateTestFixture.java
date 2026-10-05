package dev.matswuuu.simulator.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import org.bukkit.entity.Player;
import ru.cristalix.core.coupons.Coupon;
import ru.cristalix.core.coupons.CouponActivationResult;
import ru.cristalix.core.coupons.CouponData;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.invoice.BalanceData;
import ru.cristalix.core.invoice.IInvoiceService;
import ru.cristalix.core.invoice.Invoice;
import ru.cristalix.core.invoice.InvoiceResult;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Scaffolding for the donate suites.
 *
 * <p>{@link DonateService#getBalance} reads exactly three things: the player's uuid, the player's
 * fake-balance overlay and whatever {@code IInvoiceService} hands back. None of those three needs a
 * running server, so the whole of {@code getBalance} is reachable from a plain unit test — what it
 * cannot be is reached through {@code SimulatorPlayer} itself, which is abstract and whose
 * {@code getPlayer()} declares a Bukkit return type the test runtime classpath does not carry. See
 * {@link TestPlayer} and the matching {@code DonateTestFixture*} exclusion in
 * {@code plugin/build.gradle.kts} for why that forces the player out into this separate class.
 */
final class DonateTestFixture {

    private DonateTestFixture() {
    }

    /**
     * The one public {@link BalanceData} constructor takes the two immutable halves of the shape —
     * {@code balanceId} and {@code totalCrystals} — and leaves the three mutable counters at zero,
     * so a fake cannot produce a populated balance from the constructor alone and has to call the
     * three setters as well.
     */
    static BalanceData balance(int balanceId, int totalCrystals, int crystals, int coins, int visualCoins) {
        BalanceData balance = new BalanceData(balanceId, totalCrystals);
        balance.setCrystals(crystals);
        balance.setCoins(coins);
        balance.setVisualCoins(visualCoins);
        return balance;
    }

    /**
     * {@code ConfigSupplier} is not a functional interface — it declares {@code get()} and
     * {@code onReload(Consumer, Consumer)} — so a fixture cannot hand one back as a lambda and has
     * to implement both. A real {@link DonateConfig} is supplied rather than a {@code null} so that
     * a test which one day does reach the config path fails on something real instead of on a
     * {@code NullPointerException} it cannot read; {@code getBalance} itself reads no config, and the
     * reload callback pair is ignored because nothing here reloads.
     */
    static ConfigSupplier<DonateConfig> config(DonateConfig value) {
        return new ConfigSupplier<DonateConfig>() {
            @Override
            public DonateConfig get() {
                return value;
            }

            @Override
            public void onReload(Consumer<DonateConfig> before, Consumer<DonateConfig> after) {
            }
        };
    }

    /**
     * The three abstract members are never read by the code under test, but
     * {@code SimulatorPlayer}'s constructor calls two of them, so they have to answer something.
     * {@code null} is safe: {@code getBalance} reads {@code getId()} and {@code getFakeBalance()}
     * and nothing else on the player.
     */
    static final class TestPlayer extends SimulatorPlayer {

        TestPlayer(UUID id) {
            super(id);
        }

        /**
         * {@code null} rather than the inherited {@code Bukkit.getPlayer(id)}, which needs a running
         * server. {@code getBalance} never calls it — the permission check that does lives on
         * {@code proceedPurchase} — so answering it here costs the suite nothing.
         *
         * <p>Overriding it does not make the build's {@code DonateTestFixture*} test exclusion
         * redundant: JUnit discovery reflects over a candidate's whole method list, and the override
         * still declares {@code org.bukkit.entity.Player} as its return type.
         */
        @Override
        public Player getPlayer() {
            return null;
        }

        @Override
        public SimulatorPlayerInventory createInventory() {
            return null;
        }

        @Override
        public SimulatorPlayerSettings createSettings() {
            return null;
        }

        @Override
        public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
            return null;
        }
    }

    /**
     * Answers one fixed {@link BalanceData}, and is inert everywhere else.
     *
     * <p>One instance is built up front and handed out on every call rather than a fresh balance per
     * call, which is deliberate: {@code getBalance} copies precisely so the object Core API caches is
     * left alone, and that is only observable if the fake hands out the same instance every time.
     *
     * <p>{@code bill} is never on the path under test and a fake that threw there would only report a
     * failure the production code never had the chance to cause, so it completes empty rather than
     * throwing. {@code getBalanceData} completes rather than completing exceptionally because
     * {@code getBalance} attaches a {@code thenApply} rather than an exception handler: a failure
     * there would surface as a {@code CompletionException} and hide whatever the copy actually did.
     *
     * <p>{@code IInvoiceService} extends {@code IService}, whose only two members ({@code enable}
     * and {@code disable}) are default, so there is nothing else to implement.
     */
    static final class StubInvoiceService implements IInvoiceService {

        private final BalanceData balanceData;

        StubInvoiceService(BalanceData balanceData) {
            this.balanceData = balanceData;
        }

        @Override
        public CompletableFuture<InvoiceResult> bill(UUID playerId, Invoice invoice) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<BalanceData> getBalanceData(UUID playerId) {
            return CompletableFuture.completedFuture(balanceData);
        }
    }

    /**
     * Every member is inert rather than throwing, for the same reason {@link StubInvoiceService} is:
     * a fake that threw would report a failure the production code never had the chance to cause.
     * {@code getBalance} reads neither coupons nor the config, but {@link ICouponsService} and
     * {@link ConfigSupplier} are both constructor parameters of {@link DonateService} and so have to
     * be supplied — a stub reaching this class is the price of not standing up a server.
     *
     * <p>{@code getDiscount} is the one member that is not inert, because {@code DonateService} sums
     * it into the price it bills. It answers a fixed percentage rather than reading the player, so a
     * suite can price the same product at several discounts off one player; the no-arg constructor
     * answers zero, which is what a suite that never touches pricing wants.
     *
     * <p>{@code ICouponsService} extends {@code IService}, whose only two members ({@code enable}
     * and {@code disable}) are default, so only the five declared methods are left to answer.
     */
    static final class StubCouponsService implements ICouponsService {

        private final int discountPercent;

        StubCouponsService() {
            this(0);
        }

        StubCouponsService(int discountPercent) {
            this.discountPercent = discountPercent;
        }

        @Override
        public CompletableFuture<List<Coupon>> getAvailableCoupons() {
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public CompletableFuture<CouponData> getCouponData(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CouponData getCachedData(UUID playerId) {
            return null;
        }

        @Override
        public CompletableFuture<CouponData> cacheData(UUID playerId) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<CouponActivationResult> activateCoupon(UUID playerId, String code) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public int getDiscount(UUID playerId) {
            return discountPercent;
        }
    }
}
