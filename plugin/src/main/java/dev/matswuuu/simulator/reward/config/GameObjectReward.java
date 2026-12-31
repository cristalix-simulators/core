package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.simulator.random.BigNumberRange;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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
    /**
     * How many to give, drawn from the range each time. A single value in the config gives exactly
     * that many.
     */
    @NotNull
    private BigNumberRange quantity = new BigNumberRange();
    /**
     * A part of what the player has of the same object, in percent, given instead of {@link #quantity} when it is
     * above 0. For example 10 gives a tenth of the balance of the player, rounded to a whole number.
     */
    @DecimalMin("0")
    @DecimalMax("100")
    private double percent = 0;
    /**
     * The chance the reward is given at all.
     */
    @DecimalMin("0")
    @DecimalMax("1")
    private double probability = 1;

    public boolean isPercent() {
        return percent > 0;
    }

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
