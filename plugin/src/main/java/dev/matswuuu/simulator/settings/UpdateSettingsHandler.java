package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;

public interface UpdateSettingsHandler {

    void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings);

}
