package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.config.ConfigSupplier;

public class LootBoxService {

    private final ConfigSupplier<LootBoxConfig> lootBoxConfig;

    public LootBoxService(ConfigSupplier<LootBoxConfig> lootBoxConfig) {
        this.lootBoxConfig = lootBoxConfig;
    }



}
