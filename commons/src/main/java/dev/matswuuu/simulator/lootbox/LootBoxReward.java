package dev.matswuuu.simulator.lootbox;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class LootBoxReward {

    @SerializedName("definition")
    private final GameObjectDefinition<?> definition;
    @SerializedName("probability")
    private final double probability;
    @SerializedName("quantity")
    private final BigNumber quantity;

}
