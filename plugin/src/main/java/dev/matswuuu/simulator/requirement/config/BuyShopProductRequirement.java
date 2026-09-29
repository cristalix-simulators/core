package dev.matswuuu.simulator.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class BuyShopProductRequirement extends Requirement {

    public static final String SHOP_NAME = "shopName";
    public static final String PRODUCT_ID = "productId";
    public static final String QUANTITY = "quantity";

    @NotBlank
    private String shopName;
    @NotBlank
    private String productId;
    @Valid
    private BigNumber quantity = new BigNumber(1);

}
