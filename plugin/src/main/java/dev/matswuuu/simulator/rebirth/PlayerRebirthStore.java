package dev.matswuuu.simulator.rebirth;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToIntBiFunction;

@Data
public class PlayerRebirthStore {

    private int rebirth;
    private int rebirthPoints;
    /**
     * key = nodeId
     * value = upgrade level (rank)
     */
    private Map<String, Integer> ranks = new HashMap<>();

    public void addUpgrade(String id, int newRank) {
        ranks.put(id, newRank);
    }

    /**
     * Points spent on the recorded ranks.
     *
     * <p>The store holds ranks but not prices - those live in the talent tree - so the caller supplies
     * {@code costForRank}, which is handed a node id and a rank and returns the points that rank cost.
     *
     * <p>A node at rank R was charged once per rank it passed, so the total adds
     * {@code costForRank(nodeId, r)} for every r in {@code 1..R}. That is the same sum Wada's
     * {@code PlayerTalentState#recalculateSpent} and {@code TalentTree#refundValue} compute, and it is
     * in points rather than in ranks: summing the rank values would refund more than was paid, because
     * a node sits at rank 1 after buying a single rank.
     *
     * <p>An unknown node id is whatever the lookup prices it at. Skipping those silently is deliberate:
     * a config that drops or renames a node must not lock a player out of the refund for everything
     * else they own.
     */
    public int getTotalSpend(ToIntBiFunction<String, Integer> costForRank) {
        return ranks.entrySet().stream()
                .mapToInt(entry -> {
                    int spent = 0;
                    for (int rank = 1; rank <= entry.getValue(); rank++) {
                        spent += costForRank.applyAsInt(entry.getKey(), rank);
                    }
                    return spent;
                })
                .sum();
    }

    /**
     * Drops every rank, credits back what they were worth, and returns the amount credited.
     *
     * <p>All three steps live here on purpose. The total can only be computed from the ranks, so
     * clearing them first and asking afterwards is a guaranteed zero - a silent full refund that also
     * reaches the player as a zero in the notification. Doing it here means the refund is always read
     * while the ranks that justify it still exist, and no caller can end up with the ranks dropped and
     * the balance not yet credited.
     */
    public int resetRanks(ToIntBiFunction<String, Integer> costForRank) {
        int refund = getTotalSpend(costForRank);
        ranks.clear();
        rebirthPoints += refund;
        return refund;
    }

    /**
     * Stores a copy of the given ranks.
     *
     * <p>{@link #resetRanks} clears the map in place, so the store cannot keep whatever instance it is
     * handed: an immutable map from a caller or a deserializer would make the reset throw
     * {@link UnsupportedOperationException} instead of paying the player out.
     */
    public void setRanks(Map<String, Integer> ranks) {
        this.ranks = ranks != null ? new HashMap<>(ranks) : new HashMap<>();
    }

}
