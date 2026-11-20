package dev.matswuuu.simulator.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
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
    public static final String SUCCESS = "success";

    @NotBlank
    private String objectType;
    private boolean countFailures;
    @Valid
    @NotNull
    private BigNumber count;

}
