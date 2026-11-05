package dev.matswuuu.simulator.rebirth;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("currentRebirth")
    private int currentRebirth;
    @SerializedName("approximateRebirthLeftMillis")
    private long approximateRebirthLeftMillis;
    @SerializedName("mainRequirement")
    private RequirementData mainRequirement;
    @SerializedName("requirements")
    private List<RequirementData> requirements;
    @SerializedName("rewards")
    private List<Reward> rewards;

    @Setter
    @Getter
    public static class Reward {

        @SerializedName("description")
        private RewardDescription description;

    }

}
