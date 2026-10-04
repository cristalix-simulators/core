package dev.matswuuu.simulator.battlepass.tooltip;

import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.GenericUtils;
import gg.cristalix.wada.common.menu.tooltip.Tooltip;

public interface TooltipProvider<T extends Reward> {

    default boolean supports(Reward reward) {
        return GenericUtils.matchByGenericInterface(getClass(), reward);
    }

    Tooltip getTooltip(T reward);

}
