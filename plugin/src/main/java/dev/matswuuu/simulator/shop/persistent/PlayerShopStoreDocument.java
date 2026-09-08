package dev.matswuuu.simulator.shop.persistent;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.PlayerShopStore;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class PlayerShopStoreDocument {

    private Map<String, BigNumber> boughtProducts = new HashMap<>();

    public static PlayerShopStoreDocument from(PlayerShopStore store) {
        PlayerShopStoreDocument document = new PlayerShopStoreDocument();
        document.setBoughtProducts(new HashMap<>(store.getBoughtProducts()));
        return document;
    }

    public static PlayerShopStore to(PlayerShopStoreDocument document) {
        PlayerShopStore store = new PlayerShopStore();
        if (document.getBoughtProducts() != null) {
            store.setBoughtProducts(new HashMap<>(document.getBoughtProducts()));
        }
        return store;
    }
}
