package dev.matswuuu.simulator.settings;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;

import java.util.HashSet;
import java.util.Set;

public class PlayerSettingsService {

    private final Set<UpdateSettingsHandler<?, ?>> handlers = new HashSet<>();
    private final MessageService messageService;

    public PlayerSettingsService(MessageService messageService) {
        this.messageService = messageService;
    }

    public void registerUpdateHandler(UpdateSettingsHandler<?, ?> handler) {
        handlers.add(handler);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void callHandler(SimulatorPlayer simulatorPlayer,
                             SimulatorPlayerSettings oldSettings,
                             SimulatorPlayerSettings currentSettings,
                             UpdateSettingsHandler handler) {
        if (handler.shouldUpdate(simulatorPlayer, currentSettings, oldSettings)) {
            handler.onUpdate(simulatorPlayer, currentSettings);
        }
    }

    public void applySettings(SimulatorPlayer simulatorPlayer,
                              SimulatorPlayerSettings settings) {
        SimulatorPlayerSettings oldSettings = simulatorPlayer.getSettings();
        handlers.forEach(handler -> callHandler(simulatorPlayer, oldSettings, settings, handler));

        simulatorPlayer.setSettings(settings);
        messageService.send(simulatorPlayer.getPlayer(), "sim:ref-settings", settings);
    }

}
