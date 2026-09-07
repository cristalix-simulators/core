package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

@Data
public class ShopProduct {

    private GameObject gameObject;
    private BigNumber quantity;
    private Set<GameResource> resourcePrice;

    @SuppressWarnings("unchecked")
    public <T extends GameObject> T getGameObject() {
        return (T) gameObject;
    }

    public boolean canBuy(Collection<GameResource> resources) {
        for (GameResource priceResource : getResourcePrice()) {
            GameResource gameResource = resources.stream()
                    .filter(resource -> Objects.equals(resource.getName(), priceResource.getName()))
                    .findFirst()
                    .orElse(null);
            if (gameResource == null || gameResource.getValue().lessThan(priceResource.getValue())) return false;
        }

        return true;
    }

}
