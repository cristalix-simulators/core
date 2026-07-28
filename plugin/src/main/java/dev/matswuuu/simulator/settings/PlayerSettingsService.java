package dev.matswuuu.simulator.settings;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;

import java.util.HashSet;
import java.util.Set;

public class PlayerSettingsService {

    private final Set<UpdateSettingsHandler> handlers = new HashSet<>();
    private final MessageService messageService;

    public PlayerSettingsService(MessageService messageService) {
        this.messageService = messageService;
    }

    public void registerUpdateHandler(UpdateSettingsHandler handler) {
        handlers.add(handler);
    }

    public void updateSettings(SimulatorPlayer simulatorPlayer,
                               SimulatorPlayerSettings settings) {
        simulatorPlayer.setSettings(settings);
        handlers.forEach(handler -> handler.onUpdate(simulatorPlayer, settings));
        messageService.send(simulatorPlayer.getPlayer(), "sim:ref-settings", settings);
    }

}
