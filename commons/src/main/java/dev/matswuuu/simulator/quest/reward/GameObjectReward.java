package dev.matswuuu.simulator.quest.reward;

import dev.matswuuu.simulator.game.GameObject;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class GameObjectReward extends QuestReward {

    private GameObject gameObject;

}
