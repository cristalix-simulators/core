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

class BattlePassSkipLevelDonateProcessorTest {

    private static final int LEVELS = 10;

    private TestPlayer player;
    private BattlePassSkipLevelDonateProcessor processor;

    @BeforeEach
    void setUp() {
        // NotificationService is a static singleton reached statically by DonateService#processPurchase,
        // so constructing it is what makes the purchase reachable without a Bukkit player. Its message
        // service is null on purpose: TestPlayer#getPlayer answers null, which is the branch that queues
        // the confirmation instead of sending it through a channel.
        new NotificationService(null);

        player = new TestPlayer(UUID.randomUUID());
        processor = new BattlePassSkipLevelDonateProcessor(supplier(battlePassConfig(LEVELS)));
    }

    /**
     * The id is the whole of the contract with the client and the config, and a processor that claimed
     * an id it does not own would steal that purchase from whichever processor does.
     */
    @Test
    void claimsTheSkipIdAndNothingElse() {
        assertTrue(supports(BattlePassSkipLevelDonateProcessor.ID));

        assertFalse(supports(BattlePassPremiumDonateProcessor.PREMIUM_ID),
                "the pass itself is a different product with a different grant");
        assertFalse(supports("gift-battle-pass"),
                "a gift is granted to somebody else and is not this processor's to hand out");
    }

    /**
     * The count is the number of levels, so a purchase of count 3 from level 2 lands on level 5 — the
     * listener passes the event's skip as the count, and this is what reads it back.
     */
    @Test
    void grantsAsManyLevelsAsThePurchaseCount() {
        PlayerBattlePassStore store = player.getBattlePassStore();
        store.setLevel(2);

        processor.process(player, purchase(3));

        assertEquals(5, store.getLevel(), "the skip must move the player up by its own count");
        assertFalse(store.isPremium(), "a level skip must not hand out the pass itself");
    }

    /**
     * A level past the last configured one has no entry behind it, and {@code BattlePassMenu} reads the
     * current level out of that same list — so the skip is capped rather than added blindly.
     */
    @Test
    void stopsAtTheLastConfiguredLevel() {
        PlayerBattlePassStore store = player.getBattlePassStore();
        store.setLevel(LEVELS - 1);

        processor.process(player, purchase(5));

        assertEquals(LEVELS, store.getLevel(), "the skip must not push the level past the last configured one");
    }

    /**
     * The listener bounds the skip before billing, but a count that would move the player backwards
     * must not be able to: the store's level is settable, and this is the last line in front of it.
     */
    @Test
    void ignoresACountThatWouldNotMoveTheLevelForwards() {
        PlayerBattlePassStore store = player.getBattlePassStore();
        store.setLevel(4);

        processor.process(player, purchase(0));
        assertEquals(4, store.getLevel(), "a skip of nothing must leave the level alone");

        processor.process(player, purchase(-2));
        assertEquals(4, store.getLevel(), "a negative count must not move the player backwards");
    }

    /**
     * The end a purchase actually runs through. {@code DonateService#getDonateProcessor} throws for an id
     * no processor claims, so this is the guarantee that skipping a level can complete at all — the
     * listener never granted the levels itself, so without this the purchase would resolve to nothing.
     *
     * <p>The invoice and coupon services are null because billing has already happened by the time this
     * runs, and nothing on this path reads either of them.
     */
    @Test
    void aPurchaseThroughTheDonateServiceGrantsTheLevels() {
        DonateService donateService = new DonateService(null, null, supplier(new DonateConfig()));
        donateService.registerProcessor(processor);
        player.getBattlePassStore().setLevel(1);

        donateService.processPurchase(player, purchase(2));

        PlayerBattlePassStore store = player.getBattlePassStore();
        assertEquals(3, store.getLevel(), "a completed purchase must leave the player that many levels up");
        assertEquals(2, player.getPurchasedDonate()
                        .getOrDefault(BattlePassSkipLevelDonateProcessor.ID, 0),
                "the purchase must still be recorded against the product");
    }

    private boolean supports(String id) {
        return processor.supports(player, purchase(1, id));
    }

    private PurchaseData<Void> purchase(int count) {
        return purchase(count, BattlePassSkipLevelDonateProcessor.ID);
    }

    private PurchaseData<Void> purchase(int count, String id) {
        return new PurchaseData<>(id, count, null, null);
    }

    private BattlePassConfig battlePassConfig(int levelCount) {
        List<BattlePassLevel> levels = new ArrayList<>(levelCount);
        for (int i = 0; i < levelCount; i++) {
            BattlePassLevel level = new BattlePassLevel();
            level.setRequiredXp(100);
            levels.add(level);
        }

        BattlePassConfig config = new BattlePassConfig();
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
