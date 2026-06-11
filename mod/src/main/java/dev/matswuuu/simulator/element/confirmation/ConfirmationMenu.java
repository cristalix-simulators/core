package dev.matswuuu.simulator.element.confirmation;

import gg.cristalix.enginex.element.screen.type.GuiScreenResize;

public class ConfirmationMenu extends GuiScreenResize<ConfirmationElement> {

    public ConfirmationMenu() {
        super(new ConfirmationElement());
        setOpenAnimation(true);
        setCloseAnimation(true);
    }

}
