package dev.matswuuu.simulator.guide.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AwakeObjectRequirement extends Requirement {

    public static final String OBJECT_TYPE = "objectType";
    public static final String AWAKE_COUNT = "awakeCount";

    @NotBlank
    private String objectType;
    @Valid
    @NotNull
    private BigNumber count;

}
