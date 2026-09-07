package dev.matswuuu.simulator.shop.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class ShopConfig {

    @NotEmpty
    private Set<ShopDefinition> shops;

}
