package dev.matswuuu.simulator.world.provider;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.world.LootBoxWorldEntity;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;

import java.util.List;
import java.util.Objects;

public class LootBoxEntityProvider implements WorldEntityProvider {

    private final LootBoxService lootBoxService;
    private final ConfigSupplier<LootBoxConfig> lootBoxConfig;

    public LootBoxEntityProvider(LootBoxService lootBoxService,
                                 ConfigSupplier<LootBoxConfig> lootBoxConfig) {
        this.lootBoxService = lootBoxService;
        this.lootBoxConfig = lootBoxConfig;
    }

    private LootBoxWorldEntity getMetadata(ServerLootBox lootBox,
                                           LootBoxDefinition definition) {
        LootBoxWorldEntity metadata = new LootBoxWorldEntity();
        metadata.setDisplayName(definition.getSettings().getTitle());
        metadata.setDisplay(definition.getItemDisplay());
        metadata.setLocation(MessageUtils.toArray(lootBox.getEntity().getLocation()));
        metadata.setPrice(lootBox.getPrice());
        metadata.setRewards(lootBox.getRewards());
        metadata.setMenuDisplay(definition.getMenuDisplay());
        return metadata;
    }

    @Override
    public List<? extends WorldEntity> getEntities(SimulatorWorldDefinition worldDefinition,
                                                   SimulatorWorld simulatorWorld) {
        var world = simulatorWorld.getMap().getWorld();
        return lootBoxService.getLootBoxes().stream()
                .filter(lootBox -> lootBox.getEntity().getLocation().getWorld() == world)
                .map(lootBox -> lootBoxConfig.get().getLootBoxes().stream()
                        .filter(definition -> definition.getId().equals(lootBox.getId()))
                        .findFirst()
                        .map(definition -> getMetadata(lootBox, definition))
                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

}