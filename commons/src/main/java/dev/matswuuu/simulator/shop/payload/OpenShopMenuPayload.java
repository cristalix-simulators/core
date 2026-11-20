package dev.matswuuu.simulator.shop.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.Shop;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenShopMenuPayload {

    public static final String CHANNEL = "sim:o-shop-menu";

    @SerializedName("shop")
    private Shop shop;
    /**
     * Countable items the player can pay the shop with, at the quantity they hold.
     */
    @SerializedName("balance")
    private List<GameObject> balance;
    @SerializedName("boughtProducts")
    private Map<String, BigNumber> boughtProducts;
    @SerializedName("maxQuantities")
    private Map<String, BigNumber> maxQuantities;

    @SuppressWarnings("unchecked")
    public <T extends GameObject & CountableItem> List<T> getBalance() {
        return (List<T>) (List<?>) balance;
    }

}
