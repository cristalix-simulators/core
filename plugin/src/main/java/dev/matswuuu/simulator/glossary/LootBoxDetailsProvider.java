package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;

public class LootBoxDetailsProvider implements GlossaryDetailsProvider {

    private final Map<String, GlossaryObjectDetails> details = new HashMap<>();

    public LootBoxDetailsProvider(LootBoxService lootBoxService,
                                  SimulatorWorldService worldService) {
        for (ServerLootBox lootBox : lootBoxService.getLootBoxes()) {
            World world = lootBox.getEntity().getLocation().getWorld();
            String worldId = worldService.getWorld(world)
                    .map(SimulatorWorld::getId)
                    .orElseThrow(() -> new IllegalStateException("World not found for loot box: %s".formatted(lootBox.getId())));

            for (LootBoxReward reward : lootBox.getRewards()) {
                GameObject gameObject = reward.getGameObject();
                GlossaryObjectDetails objectDetails = GlossaryObjectDetails.builder()
                        .worldId(worldId)
                        .build();
                details.putIfAbsent(gameObject.getName(), objectDetails);
            }
        }
    }

    @Override
    public Map<String, GlossaryObjectDetails> getDetails() {
        return details;
    }

}