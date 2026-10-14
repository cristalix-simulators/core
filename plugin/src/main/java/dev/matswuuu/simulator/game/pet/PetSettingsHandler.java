package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;

public class PetSettingsHandler implements UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings> {

    public PetSettingsHandler() {
    }

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.getPets() != currentSettings.getPets();
    }


    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        
    }

}
