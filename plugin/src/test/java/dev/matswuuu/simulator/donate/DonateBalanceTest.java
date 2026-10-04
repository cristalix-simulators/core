package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.donate.config.DonateConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.cristalix.core.invoice.BalanceData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/**
 * Pins how {@link DonateService#getBalance} merges a player's fake balance onto the one Core API
 * reports.
 *
 * <p>The merge is three independent sums — {@code crystals}, {@code coins} and {@code visualCoins} —
 * each reading its own getter off the source and adding its own key out of the overlay map. Those
 * three lines are near-identical, which is exactly why a copy/paste slip in one of them is invisible
 * until a real player's numbers disagree with each other: with {@code crystals == 0} a coins line fed
 * from {@code getCrystals()} produces {@code 0}, and every consumer that reports
 * {@code crystals + coins} — {@code DonateCurrencyAdapter#getBalance} among them — then shows a
 * player who is holding bonus coins as holding nothing at all.
 *
 * <p>Every case here states all three counters, because a single-field assertion cannot tell a wrong
 * sum from a right one that happened to be fed the wrong getter.
 */
class DonateBalanceTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    private DonateTestFixture.TestPlayer player;

    @BeforeEach
    void setUp() {
        player = new DonateTestFixture.TestPlayer(PLAYER_ID);
    }

    /**
     * The reported symptom, and the case the three merge lines cannot be written correctly by
     * accident: with {@code crystals == 0} any coins line fed from {@code getCrystals()} reads as a
     * player with no coins rather than as obviously doubled numbers. The summed assertion is the one
     * consumers actually compute, so it is asserted alongside the raw field rather than instead of it.
     */
    @Test
    void keepsRealCoinsWhenThePlayerHasNoCrystals() {
        DonateService donateService = serviceOver(DonateTestFixture.balance(1, 0, 0, 5000, 0));

        BalanceData balance = donateService.getBalance(player).join();

        assertEquals(5000, balance.getCoins(),
                "a coins line fed from the crystals getter reports 0 for a player holding only coins");
        assertEquals(5000, balance.getCrystals() + balance.getCoins(),
                "the summed balance consumers read must be the coins the player actually holds");
    }

    /**
     * All three counters non-zero and pairwise different, so a merge that aliased any two of them
     * — by reading the same getter twice, or by writing two fields from one sum — cannot pass. The
     * values are deliberately not equal to each other: {@code crystals == coins} would let an
     * aliased pair report the right numbers.
     */
    @Test
    void carriesTheThreeCountersIndependently() {
        DonateService donateService = serviceOver(DonateTestFixture.balance(1, 0, 1000, 3000, 7000));

        BalanceData balance = donateService.getBalance(player).join();

        assertEquals(1000, balance.getCrystals(), "crystals must come from the crystals getter");
        assertEquals(3000, balance.getCoins(), "coins must come from the coins getter");
        assertEquals(7000, balance.getVisualCoins(), "visual coins must come from the visual coins getter");
    }

    /**
     * {@code balanceId} and {@code totalCrystals} have no setters — the copy has to be built through
     * the same constructor, so the two immutable halves are either carried or defaulted to zero. A
     * copy built with anything else would silently answer {@code 0} for a player's real balance id.
     */
    @Test
    void preservesTheBalanceIdAndTotalCrystals() {
        DonateService donateService = serviceOver(DonateTestFixture.balance(77, 4200, 10, 20, 30));

        BalanceData balance = donateService.getBalance(player).join();

        assertEquals(77, balance.getBalanceId(), "the balance id has no setter and must be carried");
        assertEquals(4200, balance.getTotalCrystals(), "the total crystals must be carried too");
    }

    /**
     * The overlay keys and the fields they feed are named independently, so all three are given at
     * once — but over a real balance that is non-zero and pairwise different ({@code 7/11/13}), not
     * over an empty one. Over zeros this case is blind to the slip the suite exists for: a coins line
     * fed from {@code getCrystals()} still reports {@code 0 + 200 == 200} and passes. With a base
     * that is not all zeros, every expected value is a sum no other getter can reproduce — the
     * aliased coins reads {@code 7 + 200 = 207} against the {@code 211} asserted below.
     */
    @Test
    void appliesTheFakeBalanceOverlayToItsOwnField() {
        // Copied into a HashMap rather than handed over as the Map.of(...) it is written as, because
        // production holds a mutable map and GiveFakeBalanceCommand puts into it; a fixture that
        // supplied an immutable one would pass a contract the player never actually offers.
        player.setFakeBalance(new HashMap<>(Map.of("crystals", 100, "coins", 200, "visualCoins", 300)));
        DonateService donateService = serviceOver(DonateTestFixture.balance(1, 0, 7, 11, 13));

        BalanceData balance = donateService.getBalance(player).join();

        assertEquals(107, balance.getCrystals(), "the \"crystals\" overlay key must feed the crystals field");
        assertEquals(211, balance.getCoins(), "the \"coins\" overlay key must feed the coins field");
        assertEquals(313, balance.getVisualCoins(),
                "the \"visualCoins\" overlay key must feed the visual coins field");
    }

    /**
     * {@code getBalance} builds a copy instead of merging onto the object it was handed, because that
     * object comes from Core API and is shared: every other caller of {@code getBalanceData} reads the
     * same instance, so a merge written in place would hand a player's /fake bonus to whoever asked
     * next. The stub hands out one instance for every call, so mutating it would be visible here.
     */
    @Test
    void leavesTheBalanceCoreApiHandedOutUntouched() {
        BalanceData shared = DonateTestFixture.balance(1, 0, 1000, 3000, 7000);
        DonateService donateService = new DonateService(new DonateTestFixture.StubInvoiceService(shared),
                new DonateTestFixture.StubCouponsService(), DonateTestFixture.config(new DonateConfig()));

        BalanceData balance = donateService.getBalance(player).join();

        assertNotSame(shared, balance,
                "the merged balance must be a copy, or the overlay leaks into every other reader");
        assertEquals(1000, shared.getCrystals(), "the source crystals must be left as they were");
        assertEquals(3000, shared.getCoins(), "the source coins must be left as they were");
        assertEquals(7000, shared.getVisualCoins(), "the source visual coins must be left as they were");
    }

    private DonateService serviceOver(BalanceData balanceData) {
        return new DonateService(new DonateTestFixture.StubInvoiceService(balanceData),
                new DonateTestFixture.StubCouponsService(), DonateTestFixture.config(new DonateConfig()));
    }
}
