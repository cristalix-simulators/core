package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Collection;

public class AwakeningMenu {

    private final MessageService messageService;

    public AwakeningMenu(MessageService messageService) {
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer, Collection<String> objectTypes) {
        var payload = new OpenAwakeningMenuPayload();
        messageService.send(simulatorPlayer.getPlayer(), "sim:awaken-open", payload);
    }

}
