package dev.matswuuu.simulator.lootbox.config;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.BukkitItemDisplay;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;

@Data
public class LootBoxDefinition {

    public static final String DONATE_KEY = "donate";

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotBlank
    private BukkitItemDisplay itemDisplay;
    @NotBlank
    private String currency;
    @NotEmpty
    private NavigableMap<@Min(1) Integer, BigNumber> price;
    @NotEmpty
    private Set<LootBoxItem> items;
    @NotBlank
    private String location;
    @NotBlank
    private String textKey;

}
