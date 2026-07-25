package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class LootBoxReward {

    private final GameObject gameObject;
    private final double probability;

}
