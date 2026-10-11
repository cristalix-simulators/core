package dev.matswuuu.simulator.shop.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Map;

@Data
public class ShopProductDefinition {

    @NotBlank
    private String name;
    @NotNull
    private BigNumber quantity = new BigNumber(1);
    @NotEmpty
    private Map<@NotBlank String, @Positive Long> price;
    private BigNumber limit = new BigNumber(-1);

}
