package dev.matswuuu.simulator.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OpenLootBoxRequirement extends Requirement {

    /**
     * Key the opened loot box is published under in a requirement listener context, so it is named
     * after the box that was opened rather than after any config field.
     */
    public static final String OPENED_LOOT_BOX_ID = "openedLootBoxId";
    public static final String COUNT = "count";

    /**
     * The loot boxes that count towards this requirement.
     *
     * <p>A list rather than one id because a loot box is one case bought in one currency:
     * {@code pet2} costs in-game currency and {@code donate-pet2} costs crystals, and a quest saying
     * "open the loot boxes with pets" means both. Naming a single one would be a decision the config
     * author has to repeat for every quest, and getting it wrong silently reads as "that currency
     * does not progress this quest".
     *
     * <p>The first entry is the one the requirement is described by, so it should be the box the
     * quest text names. {@code @NotEmpty} rather than {@code @NotBlank} on a single id: a
     * requirement that lists no box could never be progressed and would read as a permanently unmet
     * goal instead of as the broken config it is.
     */
    @NotEmpty
    private List<@NotBlank String> lootBoxIds;

    @Valid
    private BigNumber count;

    public boolean matchesLootBox(String id) {
        return lootBoxIds.contains(id);
    }

}
