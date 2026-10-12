package dev.matswuuu.simulator.booster;

import dev.matswuuu.simulator.player.SimulatorPlayer;

@FunctionalInterface
public interface BoosterThxHandler<T extends SimulatorPlayer> {

    void thx(T buyer, T thanker);

}
