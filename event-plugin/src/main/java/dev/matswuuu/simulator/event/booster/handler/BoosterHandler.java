package dev.matswuuu.simulator.event.booster.handler;

import dev.matswuuu.simulator.event.booster.config.BoosterRewardDefinition;
import dev.matswuuu.simulator.event.player.EventPlayer;

public interface BoosterHandler<T extends EventPlayer, B extends BoosterRewardDefinition> {

    String getType();

    void apply(T eventPlayer, B reward);

}
