package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattlePassPremiumDonateProcessorTest {

    private static final int BUNDLE_LEVELS = 3;
    private static final int LEVELS = 10;

    private TestPlayer player;
    private BattlePassPremiumDonateProcessor processor;

    @BeforeEach
    void setUp() {
        // NotificationService is a static singleton reached statically by DonateService#processPurchase,
        // so constructing it is what makes the purchase reachable without a Bukkit player. Its message
        // service is null on purpose: TestPlayer#getPlayer answers null, which is the branch that queues
        // the confirmation instead of sending it through a channel.
        new NotificationService(null);

        player = new TestPlayer(UUID.randomUUID());
        processor = new BattlePassPremiumDonateProcessor(supplier(battlePassConfig(BUNDLE_LEVELS, LEVELS)));
    }

    /**
     * The ids are the whole of the contract with the client and the config, and a processor that claimed
     * an id it does not own would steal that purchase from whichever processor does.
     */
    @Test
    void claimsBothPassIdsAndNothingElse() {
        assertTrue(supports(BattlePassPremiumDonateProcessor.PREMIUM_ID));
        assertTrue(supports(BattlePassPremiumDonateProcessor.SPECIAL_ID));

        assertFalse(supports("gift-battle-pass"),
                "a gift is granted to somebody else and is not this processor's to hand out");
        assertFalse(supports("pet-slot-1"), "an unrelated product must be left to its own processor");
    }

    @Test
    void refusesAPlayerWhoAlreadyHoldsThePass() {
        player.getBattlePassStore().setPremium(true);

        assertFalse(processor.canPurchase(player, purchase(BattlePassPremiumDonateProcessor.PREMIUM_ID)).allow(),
                "premium is a flag, not a period, so a second purchase buys nothing");
    }

    @Test
    void allowsAPlayerWhoDoesNotHoldThePass() {
        assertTrue(processor.canPurchase(player, purchase(BattlePassPremiumDonateProcessor.SPECIAL_ID)).allow());
    }

    /**
     * The regular pass is the premium flag alone. Were the special pass's level bundle granted here too,
     * a player paying for the plain pass would be given levels nobody bought them.
     */
    @Test
    void theRegularPassGrantsPremiumAndNoLevels() {
        PlayerBattlePassStore store = player.getBattlePassStore();
        store.setLevel(2);

        processor.process(player, purchase(BattlePassPremiumDonateProcessor.PREMIUM_ID));

        assertTrue(store.isPremium(), "the purchased pass must be recorded on the store");
        assertEquals(2, store.getLevel(), "the regular pass must not move the player up a level");
    }

    @Test
    void theSpecialPassGrantsPremiumAndItsLevelBundle() {
        PlayerBattlePassStore store = player.getBattlePassStore();
        store.setLevel(2);

        processor.process(player, purchase(BattlePassPremiumDonateProcessor.SPECIAL_ID));

        assertTrue(store.isPremium(), "the purchased pass must be recorded on the store");
        assertEquals(5, store.getLevel(), "the special pass must add the configured bundle of levels");
    }

    /**
     * A level past the last configured one has no entry behind it, and {@code BattlePassMenu} reads the
     * current level out of that same list — so the bundle is capped rather than added blindly.
     */
    @Test
    void theSpecialPassStopsAtTheLastConfiguredLevel() {
        PlayerBattlePassStore store = player.getBattlePassStore();
        store.setLevel(LEVELS - 1);

        processor.process(player, purchase(BattlePassPremiumDonateProcessor.SPECIAL_ID));

        assertEquals(LEVELS, store.getLevel(), "the bundle must not push the level past the last configured one");
        assertTrue(store.isPremium(), "hitting the cap must not cost the player the pass itself");
    }

    /**
     * The end a purchase actually runs through. {@code DonateService#getDonateProcessor} throws for an id
     * no processor claims, so this is the guarantee that buying the pass can complete at all — a grant
     * living only in the Bukkit listener would pass every test above and still leave this throwing.
     *
     * <p>The invoice and coupon services are null because billing has already happened by the time this
     * runs, and nothing on this path reads either of them.
     */
    @Test
    void aPurchaseThroughTheDonateServiceGrantsThePass() {
        DonateService donateService = new DonateService(null, null, supplier(new DonateConfig()));
        donateService.registerProcessor(processor);
        player.getBattlePassStore().setLevel(1);

        donateService.processPurchase(player, purchase(BattlePassPremiumDonateProcessor.SPECIAL_ID));

        PlayerBattlePassStore store = player.getBattlePassStore();
        assertTrue(store.isPremium(), "a completed purchase must leave the player holding the pass");
        assertEquals(1 + BUNDLE_LEVELS, store.getLevel(),
                "the special pass must add its levels through the purchase too");
        assertEquals(1, player.getPurchasedDonate()
                        .getOrDefault(BattlePassPremiumDonateProcessor.SPECIAL_ID, 0),
                "the purchase must still be recorded against the product");
    }

    private boolean supports(String id) {
        return processor.supports(player, purchase(id));
    }

    private PurchaseData<Void> purchase(String id) {
        return new PurchaseData<>(id, 1, null, null);
    }

    private BattlePassConfig battlePassConfig(int bundleLevels, int levelCount) {
        List<BattlePassLevel> levels = new ArrayList<>(levelCount);
        for (int i = 0; i < levelCount; i++) {
            BattlePassLevel level = new BattlePassLevel();
            level.setRequiredXp(100);
            levels.add(level);
        }

        BattlePassConfig config = new BattlePassConfig();
        config.setBundleLevels(bundleLevels);
        config.setLevels(levels);
        return config;
    }

    /**
     * {@code ConfigSupplier} is not a functional interface — it declares {@code get()} and
     * {@code onReload(Consumer, Consumer)} — so a test cannot hand one in as a lambda. Nothing reloads
     * here, so the callback pair is ignored.
     */
    private static <T> ConfigSupplier<T> supplier(T value) {
        return new ConfigSupplier<T>() {
            @Override
            public T get() {
                return value;
            }

            @Override
            public void onReload(@NotNull Consumer<T> before, @NotNull Consumer<T> after) {
            }
        };
    }

    /**
     * {@code null} rather than the inherited {@code Bukkit.getPlayer(id)}, which needs a running server.
     * It is what makes the purchase confirmation take its queueing branch instead of reaching the
     * message channel. The other three abstract members are never read here either, but
     * {@code SimulatorPlayer}'s constructor calls two of them, so they have to answer something.
     *
     * <p>Nested rather than a separate top-level fixture on purpose: JUnit discovers every class in the
     * test output and reflects over a candidate's whole method list, so a {@code SimulatorPlayer}
     * subclass of its own would need a test exclusion — see the note on {@code DonateTestFixture} in
     * {@code plugin/build.gradle.kts}. A nested class is not a candidate, and no test method here
     * declares a Bukkit-typed member.
     */
    private static final class TestPlayer extends SimulatorPlayer {

        TestPlayer(UUID id) {
            super(id);
        }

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

}
