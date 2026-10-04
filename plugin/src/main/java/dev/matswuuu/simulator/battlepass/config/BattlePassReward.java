package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.config.wada.battlepass.TooltipProperties;
import dev.matswuuu.config.wada.icon.AbstractIconProperties;
import dev.matswuuu.simulator.reward.config.Reward;
import gg.cristalix.wada.common.economy.Quality;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BattlePassReward {

    @NotNull
    @Valid
    private Reward reward;
    @NotNull
    @Valid
    private AbstractIconProperties icon;
    @NotNull
    @Valid
    private QualityProperties quality;
    @Valid
    private TooltipProperties tooltip = new TooltipProperties();

    public gg.cristalix.wada.component.menu.battlepass.data.reward.Reward create() {
        return gg.cristalix.wada.component.menu.battlepass.data.reward.Reward.builder()
//                .quality(quality.create())
                .quality(Quality.COMMON)
                .icon(icon.createIcon())
                .tooltip(tooltip.create())
                .build();
    }

}
