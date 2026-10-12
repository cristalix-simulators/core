package dev.matswuuu.simulator.booster;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface BoosterThxHandler<T extends SimulatorPlayer> {

    void thx(Booster booster, @Nullable T buyer, @Nullable T thanker);

}
