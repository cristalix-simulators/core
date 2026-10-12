package dev.matswuuu.simulator.stat;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface StatRecalculatedListener<T extends StatHolder> {

    void onRecalculated(T statHolder, Stat stat, BigNumber newValue);

}
