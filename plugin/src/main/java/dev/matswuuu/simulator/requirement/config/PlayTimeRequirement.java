package dev.matswuuu.simulator.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Spend a number of minutes in the game.
 *
 * <p>Progress is counted in whole minutes of the player's play time statistic: every minute the
 * statistic crosses credits one, so time played across sessions adds up.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class PlayTimeRequirement extends Requirement {

    /**
     * The key of the listener context entry that carries how many minutes were played.
     */
    public static final String MINUTES = "playTimeMinutes";

    @Valid
    @NotNull
    private BigNumber minutes = new BigNumber(1);

}
