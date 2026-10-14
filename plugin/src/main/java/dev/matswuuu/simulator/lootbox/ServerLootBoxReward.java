package dev.matswuuu.simulator.lootbox;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ServerLootBoxReward extends LootBoxReward {

    @JsonIgnore
    private final SoundProperties onDropSound;

    public ServerLootBoxReward(GameObjectDefinition<?> definition,
                               double probability,
                               SoundProperties onDropSound) {
        super(definition, probability);
        this.onDropSound = onDropSound;
    }

}
