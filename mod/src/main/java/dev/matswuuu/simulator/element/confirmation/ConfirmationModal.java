package dev.matswuuu.simulator.element.confirmation;

import gg.cristalix.enginex.element.screen.type.GuiModal;
import lombok.Getter;

@Getter
public class ConfirmationModal extends GuiModal {

    private final ConfirmationElement element;

    public ConfirmationModal(ConfirmationElement element) {
        this.element = element;
        setCloseOnEsc(true);
        addChild(element);
    }

    @Override
    public void open() {
        element.reset();
        super.open();
    }

}
