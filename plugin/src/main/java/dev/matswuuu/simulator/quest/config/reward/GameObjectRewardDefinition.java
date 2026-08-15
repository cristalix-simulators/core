package dev.matswuuu.simulator.quest.config.reward;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class GameObjectRewardDefinition extends QuestRewardDefinition {

    @NotBlank
    private String objectName;
    @NotNull
    private BigNumber count = new BigNumber(1);

}
