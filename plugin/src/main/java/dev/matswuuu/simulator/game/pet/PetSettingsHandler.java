package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;

public class PetSettingsHandler implements UpdateSettingsHandler {

    private final MessageService messageService;

    public PetSettingsHandler(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        
    }

}
