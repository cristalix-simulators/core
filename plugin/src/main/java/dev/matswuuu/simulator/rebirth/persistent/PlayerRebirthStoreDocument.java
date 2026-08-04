package dev.matswuuu.simulator.rebirth.persistent;

import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class PlayerRebirthStoreDocument {

    private int rebirth;
    private int rebirthPoints;
    private Set<String> unlockedNodes = new HashSet<>();

    public static PlayerRebirthStoreDocument from(PlayerRebirthStore store) {
        PlayerRebirthStoreDocument document = new PlayerRebirthStoreDocument();
        document.setRebirth(store.getRebirth());
        document.setRebirthPoints(store.getRebirthPoints());
        document.setUnlockedNodes(new HashSet<>(store.getUnlockedNodes()));
        return document;
    }

    public static PlayerRebirthStore to(PlayerRebirthStoreDocument document) {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRebirth(document.getRebirth());
        store.setRebirthPoints(document.getRebirthPoints());
        store.setUnlockedNodes(new HashSet<>(document.getUnlockedNodes()));
        return store;
    }

}
