package dev.matswuuu.simulator.shop.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class ShopDefinition {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private Set<@NotBlank String> paymentResources;
    @NotEmpty
    private List<@NotNull ShopCategoryDefinition> categories;

}
