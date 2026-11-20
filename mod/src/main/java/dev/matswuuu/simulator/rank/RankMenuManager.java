package dev.matswuuu.simulator.rank;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import lombok.Getter;

/**
 * Opens the rank menu when the server sends it, and keeps the list of conditions up to
 * date as the player scrolls it and searches in it.
 */
public class RankMenuManager implements Bean {

    @Getter
    private final RankMenu menu = new RankMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                RankMenuPayload.class,
                RankMenuPayload.OPEN_RANK_MENU,
                payload -> {
                    menu.apply(payload);
                    menu.open();
                });
        MessageService.registerListener(
                RankMenuPayload.class,
                RankMenuPayload.RESPONSE_RANK_MENU,
                menu::onConditions);
    }

}
