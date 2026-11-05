package dev.matswuuu.simulator.shop.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class BuyShopProductPayload {

    public static final String CHANNEL = "sim:buy-shop-p";

    @SerializedName("shopId")
    private String shopId;
    @SerializedName("productName")
    private String productName;
    @SerializedName("amount")
    private BigNumber amount;

}
