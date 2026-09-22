package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class RebirthTalentNode implements HasRewards {

    @NotEmpty
    private List<@Valid Reward> rewards;

    @Override
    public List<Reward> getRewards() {
        return rewards;
    }

}
