package dev.matswuuu.simulator.guide;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import lombok.Getter;

public class GuideMenuManager implements Bean {

    @Getter
    private final GuideMenu menu = new GuideMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenGuideMenuPayload.class, "sim:guide-open-menu",
                payload -> {
                    menu.setCategories(payload.getCategories());
                    menu.open();
                }
        );
    }

}
