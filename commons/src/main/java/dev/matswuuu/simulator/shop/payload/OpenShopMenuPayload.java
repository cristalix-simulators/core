package dev.matswuuu.simulator.shop.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.Shop;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenShopMenuPayload {

    public static final String CHANNEL = "sim:o-shop-menu";

    @SerializedName("shop")
    private Shop shop;
    @SerializedName("playerResources")
    private Collection<GameResource> playerResources;
    @SerializedName("boughtProducts")
    private Map<String, BigNumber> boughtProducts;
    @SerializedName("maxQuantities")
    private Map<String, BigNumber> maxQuantities;

}
