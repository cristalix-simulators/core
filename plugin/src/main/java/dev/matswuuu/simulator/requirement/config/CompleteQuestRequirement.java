package dev.matswuuu.simulator.requirement.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class CompleteQuestRequirement extends Requirement {

    @NotBlank
    private String branchId;
    @Min(1)
    private int quantity;

}
