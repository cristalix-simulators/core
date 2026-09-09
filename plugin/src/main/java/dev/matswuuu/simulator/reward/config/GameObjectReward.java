package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class GameObjectReward extends Reward {

    @NotBlank
    private String name;
    @NotNull
    private BigNumber quantity;

    @Override
    public boolean isAncestorTo(Reward reward) {
        if (!(reward instanceof GameObjectReward gameObjectReward)) return false;
        return gameObjectReward.getName().equals(name);
    }

    @Override
    public boolean isOneTime() {
        return true;
    }

}
