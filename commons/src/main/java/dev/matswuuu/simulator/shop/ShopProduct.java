package dev.matswuuu.simulator.shop;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Data
public class ShopProduct {

    @SerializedName("gameObject")
    private GameObject gameObject;
    @SerializedName("quantity")
    private BigNumber quantity;
    /**
     * Countable items paying for one purchase, each carrying its required quantity.
     */
    @SerializedName("price")
    private List<GameObject> price;
    @SerializedName("limit")
    private BigNumber limit;

    @SuppressWarnings("unchecked")
    public <T extends GameObject> T getGameObject() {
        return (T) gameObject;
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject & CountableItem> List<T> getPrice() {
        return (List<T>) (List<?>) price;
    }

    public <T extends GameObject & CountableItem> boolean canBuy(Collection<? extends T> balance) {
        return canBuy(balance, null);
    }

    public <T extends GameObject & CountableItem> boolean canBuy(Collection<? extends T> balance,
                                                                 BigNumber boughtQuantity) {
        if (isLimitExceeded(boughtQuantity)) return false;
        for (GameObject priceObject : price) {
            BigNumber required = ((CountableItem) priceObject).getQuantity();
            T owned = balance.stream()
                    .filter(item -> Objects.equals(item.getStackKey(), priceObject.getStackKey()))
                    .findFirst()
                    .orElse(null);
            if (owned == null || owned.getQuantity() == null || owned.getQuantity().lessThan(required)) return false;
        }

        return true;
    }

    public boolean isLimitExceeded(BigNumber boughtQuantity) {
        return isLimitExceeded(boughtQuantity, quantity);
    }

    public boolean isLimitExceeded(BigNumber boughtQuantity, BigNumber purchaseQuantity) {
        BigNumber bought = boughtQuantity == null ? BigNumber.ZERO : boughtQuantity;
        BigNumber afterBuy = bought.add(purchaseQuantity == null ? BigNumber.ZERO : purchaseQuantity);
        return limit.greaterThan(0) && afterBuy.greaterThan(limit);
    }

}
