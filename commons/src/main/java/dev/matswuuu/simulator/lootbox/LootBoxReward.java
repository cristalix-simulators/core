package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.game.GameObject;
import lombok.Data;

@Data
public class LootBoxReward {

    private final GameObject gameObject;
    private final double probability;

}
