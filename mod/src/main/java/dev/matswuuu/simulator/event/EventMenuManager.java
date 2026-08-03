package dev.matswuuu.simulator.event;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;

public class EventMenuManager implements Bean {

    private final EventMenu eventMenu = new EventMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                EventMenuPayload.class, EventMenuPayload.OPEN_MENU,
                payload -> {
                    eventMenu.setData(payload);
                    eventMenu.open();
                }
        );
    }

}
