package dev.matswuuu.simulator.glossary;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import lombok.Getter;

public class GlossaryMenuManager implements Bean {

    @Getter
    private final GlossaryMenu menu = new GlossaryMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                GlossaryMenuPayload.class, GlossaryMenuPayload.OPEN_GLOSSARY_MENU,
                payload -> {
                    menu.setCategories(payload.getCategories(), payload.getCategory(), payload.getSelectedObject());
                    menu.open();
                }
        );
    }

}