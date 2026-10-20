package dev.matswuuu.simulator.element.error;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

public class ErrorModal extends AbstractModal {

    private final Text textElement;

    public ErrorModal() {
        this.textElement = new Text()
                .setAutoSkip(300);

        VerticalLayout textLayout = new VerticalLayout()
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(textElement);
        root.addChild(textLayout);

        setCloseOnEsc(true);
    }

    public ErrorModal setErrorText(String text) {
        textElement.setValue(text);
        setHeader(SimulatorI18n.of(SimulatorI18n.ERROR_TITLE));
        return this;
    }

}
