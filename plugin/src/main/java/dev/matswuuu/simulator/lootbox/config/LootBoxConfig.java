package dev.matswuuu.simulator.lootbox.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class LootBoxConfig {

    public static final String X3_OPEN_ID = "loot-box-x3-open";
    public static final String X5_OPEN_ID = "loot-box-x5-open";
    public static final String FAST_OPEN_ID = "loot-box-fast-open";
    public static final String AUTO_OPEN_ID = "loot-box-auto-open";

    @NotEmpty
    private Set<@Valid LootBoxDefinition> lootBoxes;

}
