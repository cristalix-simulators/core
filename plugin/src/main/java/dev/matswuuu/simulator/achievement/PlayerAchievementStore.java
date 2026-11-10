package dev.matswuuu.simulator.achievement;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
public class PlayerAchievementStore {

    /**
     * key = AchievementDefinition#getKey(), value = accumulated requirement progress. Persisted.
     */
    private Map<String, BigNumber> progress = new HashMap<>();

    /**
     * key = AchievementDefinition#getKey(), value = last value sent to the achievement service.
     * Session-only: the remote calls are idempotent, so the first sync after a join simply resends.
     * Concurrent because failed requests roll it back from the network thread.
     */
    private final Map<String, Integer> synced = new ConcurrentHashMap<>();

    public BigNumber getProgress(String key) {
        BigNumber value = progress.get(key);
        return value == null ? BigNumber.ZERO : value;
    }

    public void addProgress(String key, BigNumber amount) {
        progress.merge(key, amount, BigNumber::add);
    }

}
