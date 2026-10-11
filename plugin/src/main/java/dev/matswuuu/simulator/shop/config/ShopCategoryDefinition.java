package dev.matswuuu.simulator.shop.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ShopCategoryDefinition {

    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@NotNull ShopProductDefinition> products;

}
