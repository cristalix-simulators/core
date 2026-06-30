package dev.matswuuu.simulator.lootbox.config;

import dev.matswuuu.simulator.visual.ModelDisplay;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;
import java.util.Set;

@Data
public class LootBoxDefinition {

    public static final String DONATE_KEY = "donate";

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotBlank
    private ModelDisplay modelDisplay;
    @NotEmpty
    private Map<@NotBlank String, @NotEmpty Map<@Min(1) Integer, @Min(0) Double>> price;
    @NotEmpty
    private Set<LootBoxItem> items;

}
