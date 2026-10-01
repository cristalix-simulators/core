package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.reward.RewardDescription;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Data
public class OpenRebirthMenuPayload {

    public static final int MAX_REBIRTH = Integer.MAX_VALUE;

    private int currentRebirth;
    private long approximateRebirthLeftMillis;
    private RequirementData mainRequirement;
    private List<RequirementData> requirements;
    private List<Reward> rewards;

    @Setter
    @Getter
    public static class Reward {

        private RewardDescription description;

    }

}
