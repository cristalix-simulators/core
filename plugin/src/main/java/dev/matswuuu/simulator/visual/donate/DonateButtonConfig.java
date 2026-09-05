package dev.matswuuu.simulator.visual.donate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class DonateButtonConfig {

    @NotEmpty
    private Set<@Valid DonateButtonDefinition> buttons;

}
