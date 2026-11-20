package dev.matswuuu.simulator.achievement.persistent;

import dev.matswuuu.simulator.achievement.PlayerAchievementStore;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class PlayerAchievementStoreDocument {

    private Map<String, BigNumber> progress = new HashMap<>();

    public static PlayerAchievementStoreDocument from(PlayerAchievementStore store) {
        PlayerAchievementStoreDocument document = new PlayerAchievementStoreDocument();
        document.setProgress(new HashMap<>(store.getProgress()));
        return document;
    }

    public static PlayerAchievementStore to(PlayerAchievementStoreDocument document) {
        PlayerAchievementStore store = new PlayerAchievementStore();
        if (document.getProgress() != null) {
            store.setProgress(new HashMap<>(document.getProgress()));
        }
        return store;
    }

}
