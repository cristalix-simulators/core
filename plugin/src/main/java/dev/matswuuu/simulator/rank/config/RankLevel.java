package dev.matswuuu.simulator.rank.config;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * One rank of a condition: how much of the counter it asks for and what it grants.
 */
@Data
public class RankLevel {

    /**
     * The number of the rank. The ranks of a condition are numbered from one and go up, and
     * the number is what the menu writes next to the condition in the list on the left.
     */
    @Min(1)
    private int rank;
    /** The name of the rank, as a localization key or plain text. */
    @NotBlank
    private String displayName;
    /** How much of the counter the rank asks for. */
    @NotNull
    private BigNumber required;
    /** The stat bonus the rank grants. */
    @NotNull
    private Stat bonusStat;
    /** The icon of the rank, which is drawn in the badge on the left of the row. */
    @NotNull
    private Display display;

}
