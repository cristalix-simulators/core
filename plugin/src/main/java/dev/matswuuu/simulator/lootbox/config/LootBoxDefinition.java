package dev.matswuuu.simulator.lootbox.config;

import dev.matswuuu.simulator.lootbox.LootBoxSettings;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.item.BukkitItemDisplay;
import dev.matswuuu.simulator.world.WorldEntityDisplaySettings;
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
    private BukkitItemDisplay itemDisplay;
    @NotBlank
    private String location;
    @NotBlank
    private String textKey;

    @NotBlank
    private String currency;
    @NotEmpty
    private NavigableMap<@Min(1) Integer, BigNumber> price;
    @NotEmpty
    private Set<LootBoxRewardDefinition> rewards;
    @NotNull
    private LootBoxSettings settings;

    private WorldEntityDisplaySettings menuDisplay;
}
