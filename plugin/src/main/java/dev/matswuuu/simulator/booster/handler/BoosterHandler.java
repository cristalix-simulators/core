package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Collection;
import java.util.UUID;

public interface BoosterHandler {

    default boolean match(Booster booster) {
        return booster.getType() == getBoosterType();
    }

    Booster.Type getBoosterType();

    Collection<UUID> getPlayers(Booster booster);

    void applyBooster(SimulatorPlayer simulatorPlayer, Booster booster);

    void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster);

    void extendBooster(SimulatorPlayer simulatorPlayer, Booster booster, long milliseconds);

}
