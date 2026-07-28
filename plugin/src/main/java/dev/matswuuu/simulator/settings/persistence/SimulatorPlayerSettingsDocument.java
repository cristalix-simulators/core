package dev.matswuuu.simulator.settings.persistence;

import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.Data;

@Data
public class SimulatorPlayerSettingsDocument {

    private SimulatorPlayerSettings.Hide auras = SimulatorPlayerSettings.Hide.NONE;
    private SimulatorPlayerSettings.Hide pets = SimulatorPlayerSettings.Hide.NONE;
    private double speedMultiplier = 1;

    public static SimulatorPlayerSettingsDocument from(SimulatorPlayerSettings settings) {
        SimulatorPlayerSettingsDocument document = new SimulatorPlayerSettingsDocument();
        document.setAuras(settings.getAuras());
        document.setPets(settings.getPets());
        document.setSpeedMultiplier(settings.getSpeedMultiplier());
        return document;
    }

    public static SimulatorPlayerSettings to(SimulatorPlayerSettingsDocument document) {
        SimulatorPlayerSettings settings = new SimulatorPlayerSettings();
        settings.setAuras(document.getAuras());
        settings.setPets(document.getPets());
        settings.setSpeedMultiplier(document.getSpeedMultiplier());
        return settings;
    }

}
