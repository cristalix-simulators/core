package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class GameObjectReward extends Reward {

    public static final String TYPE = "game-object";

    @NotBlank
    private String name;
    @NotNull
    private BigNumber quantity;

    @Override
    public boolean isAncestorTo(Reward reward) {
        if (!(reward instanceof GameObjectReward)) return false;
        return ((GameObjectReward) reward).getName().equals(name);
    }

    @Override
    public boolean isOneTime() {
        return true;
    }

}
