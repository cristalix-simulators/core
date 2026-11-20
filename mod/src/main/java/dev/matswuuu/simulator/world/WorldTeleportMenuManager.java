package dev.matswuuu.simulator.world;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.world.payload.OpenTeleportWorldMenuPayload;

public class WorldTeleportMenuManager implements Bean {

    private final TeleportWorldMenu menu = new TeleportWorldMenu(new WorldInfoElement());

    @Override
    public void init() {
        MessageService.registerListener(
                OpenTeleportWorldMenuPayload.class, "sim:world-open-menu",
                payload -> {
                    menu.setWorlds(payload.getWorlds());
                    menu.open();
                }
        );
    }

    public TeleportWorldMenu getMenu() {
        return menu;
    }
}
