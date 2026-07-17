package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;

public class LootBoxService {

    private static final String ID = "loot-box";
    private final ConfigSupplier<LootBoxConfig> lootBoxConfig;

    public LootBoxService(SimulatorWorldService worldService,
                          ConfigSupplier<LootBoxConfig> lootBoxConfig) {
        this.lootBoxConfig = lootBoxConfig;

        for (SimulatorWorld simulatorWorld : worldService.getWorlds()) {
            BaseWorld map = simulatorWorld.getMap();
            map.getPoints(ID).forEach(this::initializeLootBox);
        }
    }

    private void initializeLootBox(WorldPoint point) {
        LootBoxDefinition lootBoxDefinition = lootBoxConfig.get().getDefinition(point.getTag())
                .orElseThrow(() -> new IllegalStateException("No loot box found for id: %s".formatted(point.getTag())));

        point.getBlock().setType(Material.BARRIER);

        Location location = point.getLocation();
        ArmorStand stand = location.getWorld().spawn(location, ArmorStand.class);
        stand.setInvulnerable(true);
        stand.setCanMove(false);
        stand.setCanTick(false);
        ModelDisplayUtils.applyModel(stand, lootBoxDefinition.getModelDisplay());
    }

}
