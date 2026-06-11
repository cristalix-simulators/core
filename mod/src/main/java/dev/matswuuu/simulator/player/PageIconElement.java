package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.element.CompoundDisplay;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class PageIconElement extends Button {

    @Getter
    private final CompoundDisplay display;

    public PageIconElement(InventoryPage page) {
        this.display = new CompoundDisplay()
                .setOriginAndAlign(Relative.CENTER);

        setButtonColor(ButtonColor.GRAY_62);
        setSize(new V3(64, 64));
        addChild(display);
        registerEvent(ButtonLeftActionEvent.class, event -> page.open());
    }

}
