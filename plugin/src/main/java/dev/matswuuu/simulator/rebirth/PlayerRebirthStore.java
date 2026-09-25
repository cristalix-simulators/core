package dev.matswuuu.simulator.rebirth;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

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

    public int getTotalSpend() {
        return ranks.values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

}
