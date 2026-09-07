package dev.matswuuu.simulator.shop.payload;

import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.shop.Shop;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenShopMenuPayload {

    public static final String CHANNEL = "sim:o-shop-menu";

    private Shop shop;
    private Collection<GameResource> playerResources;

}
