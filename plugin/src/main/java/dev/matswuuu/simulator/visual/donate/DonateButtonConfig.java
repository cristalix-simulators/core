package dev.matswuuu.simulator.visual.donate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class DonateButtonConfig {

    private Set<@Valid DonateButtonDefinition> buttons = Collections.emptySet();

}
