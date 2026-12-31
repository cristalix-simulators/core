package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;

/**
 * Places an object in the first world with a loot box that drops it.
 */
public class LootBoxDetailsProvider implements GlossaryDetailsProvider {

    private final Map<String, GlossaryObjectDetails> details = new HashMap<>();

    public LootBoxDetailsProvider(LootBoxService lootBoxService,
                                  SimulatorWorldService worldService) {
        Map<String, SimulatorWorld> worlds = new HashMap<>();
        for (ServerLootBox lootBox : lootBoxService.getLootBoxes()) {
            World world = lootBox.getLocation().getWorld();
            SimulatorWorld simulatorWorld = worldService.getWorld(world)
                    .orElseThrow(() -> new IllegalStateException("World not found for loot box: %s".formatted(lootBox.getId())));

            for (LootBoxReward reward : lootBox.getRewards()) {
                worlds.merge(reward.getDefinition().getName(), simulatorWorld,
                        (first, other) -> other.getIndex() < first.getIndex() ? other : first);
            }
        }

        worlds.forEach((name, first) -> details.put(name, GlossaryObjectDetails.builder()
                .worldId(first.getId())
                .build()));
    }

    @Override
    public Map<String, GlossaryObjectDetails> getDetails() {
        return details;
    }

}