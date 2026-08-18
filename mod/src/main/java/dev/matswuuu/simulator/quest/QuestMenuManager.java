package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;

public class QuestMenuManager implements Bean {

    private final QuestMenu questMenu = new QuestMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                QuestMenuPayload.class, QuestMenuPayload.OPEN_MENU,
                payload -> {
                    questMenu.setPayload(payload);
                    questMenu.open();
                }
        );
    }

}
