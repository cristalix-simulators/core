package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;

public class DisableNpcModelUpdateSettingsHandler extends HideDecorativeNpcUpdateSettingsHandler {

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isDisableNpcModel() != currentSettings.isDisableNpcModel();
    }

}
