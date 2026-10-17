package dev.matswuuu.simulator.shop.payload;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class BuyShopProductPayload {

    public static final String CHANNEL = "sim:buy-shop-p";

    private String shopId;
    private String productName;
    private BigNumber amount;

}
