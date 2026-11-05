package dev.matswuuu.simulator.shop;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

@Data
public class ShopProduct {

    @SerializedName("gameObject")
    private GameObject gameObject;
    @SerializedName("quantity")
    private BigNumber quantity;
    @SerializedName("resourcePrice")
    private Set<GameResource> resourcePrice;
    @SerializedName("limit")
    private BigNumber limit;

    @SuppressWarnings("unchecked")
    public <T extends GameObject> T getGameObject() {
        return (T) gameObject;
    }

    public boolean canBuy(Collection<GameResource> resources) {
        return canBuy(resources, null);
    }

    public boolean canBuy(Collection<GameResource> resources, BigNumber boughtQuantity) {
        if (isLimitExceeded(boughtQuantity)) return false;
        for (GameResource priceResource : getResourcePrice()) {
            GameResource gameResource = resources.stream()
                    .filter(resource -> Objects.equals(resource.getName(), priceResource.getName()))
                    .findFirst()
                    .orElse(null);
            if (gameResource == null || gameResource.getValue().lessThan(priceResource.getValue())) return false;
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
