package dev.matswuuu.simulator.glossary;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;

public class GlossaryMenuManager implements Bean {

    private GlossaryMenu menu;

    @Override
    public void init() {
        this.menu = new GlossaryMenu();

        MessageService.registerListener(
                GlossaryMenuPayload.class, GlossaryMenuPayload.OPEN_GLOSSARY_MENU,
                payload -> {
                    menu.setCategories(payload.getCategories());
                    menu.open();
                }
        );
    }

}