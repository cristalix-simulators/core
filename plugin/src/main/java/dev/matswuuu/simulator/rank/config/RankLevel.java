package dev.matswuuu.simulator.rank.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * One rank of a condition: how much of the counter it asks for and what it grants.
 */
@Data
public class RankLevel {

    /**
     * The number of the rank, which the menu writes as a roman numeral. The ranks of a
     * condition are numbered from one and go up.
     */
    @Min(1)
    private int rank;
    /** How much of the counter the rank asks for. */
    @NotNull
    private BigNumber required;
    /** The bonus the rank grants, in percent. */
    @Min(0)
    private double bonus;

}
