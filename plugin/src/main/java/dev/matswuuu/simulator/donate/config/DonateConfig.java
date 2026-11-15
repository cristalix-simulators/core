package dev.matswuuu.simulator.donate.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class DonateConfig {

    /**
     * The current season, stored with every donate transaction to split statistics by season.
     */
    @NotBlank
    private String season;
    @Max(1)
    @Min(0)
    private double globalDiscount;
    @NotEmpty
    private Set<@Valid DonateProductProperties> products;
    private Set<@Valid DonateBundle> bundles = Collections.emptySet();

}
