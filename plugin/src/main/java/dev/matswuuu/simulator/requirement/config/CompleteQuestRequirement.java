package dev.matswuuu.simulator.requirement.config;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class CompleteQuestRequirement extends Requirement {

    public static final String BRANCH_ID = "branchId";
    public static final String QUEST_ID = "questId";
    public static final String QUANTITY = "quantity";

    private String branchId;
    private String questId;
    @Min(1)
    private int quantity;

}
