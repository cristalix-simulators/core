package dev.matswuuu.simulator.guide.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class OpenLootBoxRequirement extends Requirement {

    public static final String LOOT_BOX_ID = "lootBoxId";
    public static final String COUNT = "count";

    @NotBlank
    private String lootBoxId;
    @Valid
    private BigNumber count;

}
