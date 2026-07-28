package dev.matswuuu.simulator.rebirth.config.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ResourceRebirthRequirement extends RebirthRequirement {

    @NotBlank
    private String resourceName;
    @NotNull
    private BigNumber value;

}
