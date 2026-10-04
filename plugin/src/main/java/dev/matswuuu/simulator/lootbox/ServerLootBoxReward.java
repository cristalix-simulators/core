package dev.matswuuu.simulator.lootbox;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.game.GameObject;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ServerLootBoxReward extends LootBoxReward {

    @JsonIgnore
    private final SoundProperties onDropSound;

    public ServerLootBoxReward(GameObject gameObject,
                               double probability,
                               SoundProperties onDropSound) {
        super(gameObject, probability);
        this.onDropSound = onDropSound;
    }

}
