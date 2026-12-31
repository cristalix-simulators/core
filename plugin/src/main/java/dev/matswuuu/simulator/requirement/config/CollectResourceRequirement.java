package dev.matswuuu.simulator.requirement.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CollectResourceRequirement extends BigNumberRequirement {

    public static final String RESOURCE_NAME = "collectResourceName";
    public static final String AMOUNT = "collectResourceAmount";

    @NotBlank
    private String resourceName;
}
