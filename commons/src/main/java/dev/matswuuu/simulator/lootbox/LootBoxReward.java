package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import lombok.Data;

@Data
public class LootBoxReward {

    private final GameObjectDefinition<?> definition;
    private final double probability;

}
