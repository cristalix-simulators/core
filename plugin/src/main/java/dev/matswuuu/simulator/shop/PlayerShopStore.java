package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class PlayerShopStore {

    private Map<String, BigNumber> boughtProducts = new HashMap<>();

    public static String key(String shopId, String productName) {
        return shopId + ":" + productName;
    }

    public BigNumber getBought(String productId) {
        return boughtProducts.getOrDefault(productId, BigNumber.ZERO);
    }

    public BigNumber getBought(String shopId, String productName) {
        return getBought(key(shopId, productName));
    }

    public void addBought(String productId, BigNumber quantity) {
        boughtProducts.computeIfAbsent(productId, _ -> new BigNumber(0)).add(quantity);
    }

    public void addBought(String shopId, String productName, BigNumber quantity) {
        addBought(key(shopId, productName), quantity);
    }
}
