package dev.matswuuu.simulator.lootbox.config;

import java.util.List;
import java.util.ArrayList;
import dev.matswuuu.simulator.lootbox.LootBoxSettings;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.NavigableMap;
import java.util.Set;

@Data
public class LootBoxDefinition {

    @NotBlank
    private String id;

    @NotNull
    private Display display;
    @NotBlank
    private String location;
    @NotBlank
    private String textKey;

    @NotBlank
    private String currency;
    /**
     * Resource that opens the box instead of the currency, one per roll. Optional.
     */
    private String keyCurrency;
    /**
     * Other resources whose balances the header of the box shows. Optional.
     */
    @NotNull
    private List<@NotBlank String> headerResources = new ArrayList<>();
    @NotEmpty
    private NavigableMap<@Min(1) Integer, BigNumber> price;
    @NotEmpty
    private Set<LootBoxRewardDefinition> rewards;
    @NotNull
    private LootBoxSettings settings;

}
