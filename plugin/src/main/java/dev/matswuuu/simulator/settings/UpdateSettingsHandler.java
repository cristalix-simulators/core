package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;

public interface UpdateSettingsHandler<
        T extends SimulatorPlayer,
        S extends SimulatorPlayerSettings> {

    boolean shouldUpdate(T simulatorPlayer,
                         S oldSettings,
                         S currentSettings);

    void onUpdate(T simulatorPlayer, S settings);

}
