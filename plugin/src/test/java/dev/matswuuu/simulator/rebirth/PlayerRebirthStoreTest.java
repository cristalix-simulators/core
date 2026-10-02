package dev.matswuuu.simulator.rebirth;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.ToIntBiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins what a talent tree reset hands back to the player.
 *
 * <p>The refund is the one number this store both computes and hands to the balance, so it has to be
 * the amount that was actually charged. Charging happens in
 * {@code TalentService#upgradeNode} as {@code getCostForRank(newRank)}, one call per rank reached, so
 * a node sitting at rank R cost {@code sum of getCostForRank(1..R)} - the same sum Wada's own
 * {@code PlayerTalentState#recalculateSpent} and {@code TalentTree#refundValue} compute. That sum is
 * what the live tree config makes unavoidable: every node is {@code maxRank: 1} with no
 * {@code rankCosts}, so {@code getCostForRank(1)} is the default single point and a single-rank node
 * costs exactly 1.
 *
 * <p>Two things can therefore go wrong, and both are silent - the reset still succeeds, the player
 * just ends up with the wrong balance:
 * <ul>
 *   <li>the wrong unit. Summing {@code rank + 1} counts ranks instead of points, which doubles every
 *       single-rank node (rank 1 reads as 2) and hands out rebirth points that were never paid in;</li>
 *   <li>the wrong order. {@link PlayerRebirthStore#resetRanks} clears the ranks that are the only
 *       record of what was spent, so reading the total afterwards can only ever yield 0 - which is
 *       exactly the "reset returned nothing" report, and the 0 the player was shown in the
 *       notification.</li>
 * </ul>
 */
class PlayerRebirthStoreTest {

    /** The live tree: no explicit rank costs, so every rank transition costs the Wada default of 1. */
    private static final ToIntBiFunction<String, Integer> ONE_POINT_PER_RANK =
            (nodeId, rank) -> 1;

    /**
     * The unit test. {@code rank + 1} reads a single purchased rank as 2 and would mint a point per
     * node here; the amount charged for that node is 1, so the refund has to be 2 for the two nodes
     * and not 4.
     */
    @Test
    void refundCountsPointsNotRanks() {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRanks(Map.of("1", 1, "101", 1));

        assertEquals(2, store.getTotalSpend(ONE_POINT_PER_RANK),
                "two single-rank nodes cost one point each, so the reset owes two points back");
    }

    /**
     * A node past its first rank cost a different amount at each step, so the refund has to add the
     * per-rank prices rather than assume they are equal. Rank costs of 2, 3 and 4 make 9 the only
     * defensible answer here - neither the rank count (4) nor {@code rank + 1} coincidentally
     * reaches it.
     */
    @Test
    void refundAddsEveryRankTheNodeReached() {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRanks(Map.of("218", 3));
        ToIntBiFunction<String, Integer> risingCost = (nodeId, rank) -> rank + 1;

        assertEquals(2 + 3 + 4, store.getTotalSpend(risingCost),
                "a node at rank 3 was charged the price of ranks 1, 2 and 3 in turn");
    }

    /**
     * The regression that produced the report: the total is read from the ranks, so it has to be read
     * while they are still populated. Clearing first returns 0, and the notification then tells the
     * player their tree was reset for 0 points even though {@link PlayerRebirthStore#resetRanks} is
     * reported as having paid something out.
     */
    @Test
    void resetRanksPaysOutWhatTheRanksWereWorth() {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRebirthPoints(5);
        store.setRanks(Map.of("1", 1, "101", 1, "102", 1));

        int refund = store.resetRanks(ONE_POINT_PER_RANK);

        assertEquals(3, refund, "the three purchased ranks cost three points and must come back");
        assertEquals(8, store.getRebirthPoints(), "the refund is added to the balance by the caller, "
                + "so the store only reports it");
        assertTrue(store.getRanks().isEmpty(), "a reset leaves no rank behind, or the next purchase "
                + "would be validated against upgrades the player no longer owns");
    }

    /**
     * Resetting a tree nobody has touched is a no-op the donate flow already guards against, but it
     * still has to leave the balance alone rather than credit a phantom refund.
     */
    @Test
    void resetRanksWithoutUpgradesRefundsNothing() {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRebirthPoints(7);

        assertEquals(0, store.resetRanks(ONE_POINT_PER_RANK));
        assertEquals(7, store.getRebirthPoints());
    }

    /**
     * The store cannot price a node on its own - the prices live in the talent tree - so a node id
     * that no longer exists is priced at 0 by the caller's lookup instead of throwing. A config that
     * drops or renames a node must not block a player from being refunded for the rest of their tree.
     */
    @Test
    void unknownNodesArePricedAtZeroByTheLookup() {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRanks(Map.of("1", 1, "retired-node", 2));
        ToIntBiFunction<String, Integer> knownNodesOnly = (nodeId, rank) -> "retired-node".equals(nodeId) ? 0 : 1;

        assertEquals(1, store.resetRanks(knownNodesOnly));
    }

}
