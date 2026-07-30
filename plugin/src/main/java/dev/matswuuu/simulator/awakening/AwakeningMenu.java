package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class AwakeningMenu {

    private final MessageService messageService;

    public AwakeningMenu(MessageService messageService) {
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer, Collection<String> objectTypes) {
        Map<String, String> categories = new HashMap<>();
        for (String type : objectTypes) {
            categories.put(type, type);
        }

        var payload = new AwakeningMenuPayload();
        payload.setCategories(categories);
        messageService.send(simulatorPlayer.getPlayer(), AwakeningMenuPayload.OPEN_MENU, payload);
    }

}
