package dev.matswuuu.simulator.rebirth.persistent;

import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class PlayerRebirthStoreDocument {

    private int rebirth;
    private int rebirthPoints;
    private Map<String, Integer> ranks = new HashMap<>();

    public static PlayerRebirthStoreDocument from(PlayerRebirthStore store) {
        PlayerRebirthStoreDocument document = new PlayerRebirthStoreDocument();
        document.setRebirth(store.getRebirth());
        document.setRebirthPoints(store.getRebirthPoints());
        document.setRanks(store.getRanks());
        return document;
    }

    public static PlayerRebirthStore to(PlayerRebirthStoreDocument document) {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRebirth(document.getRebirth());
        store.setRebirthPoints(document.getRebirthPoints());
        store.setRanks(document.getRanks());
        return store;
    }

}
