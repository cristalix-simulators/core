package dev.matswuuu.simulator.rebirth.persistent;

import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import lombok.Data;

@Data
public class PlayerRebirthStoreDocument {

    private int rebirth;
    private int rebirthPoints;

    public static PlayerRebirthStoreDocument from(PlayerRebirthStore store) {
        PlayerRebirthStoreDocument document = new PlayerRebirthStoreDocument();
        document.setRebirth(store.getRebirth());
        document.setRebirthPoints(store.getRebirthPoints());
        return document;
    }

    public static PlayerRebirthStore to(PlayerRebirthStoreDocument document) {
        PlayerRebirthStore store = new PlayerRebirthStore();
        store.setRebirth(document.getRebirth());
        store.setRebirthPoints(document.getRebirthPoints());
        return store;
    }

}
