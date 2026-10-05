package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

@Getter
public class PageIconElement extends Button {

    private final String displayName;
    private final CompoundDisplay display;

    public PageIconElement(String displayName, InventoryPage page) {
        this.displayName = displayName;
        this.display = new CompoundDisplay()
                .setOriginAndAlign(Relative.CENTER);

        setButtonColor(AbstractMenu.NEUTRAL_BUTTON);
        setSize(new V3(64, 64));
        addChild(display);
        setTooltip(displayName);
        registerEvent(ButtonLeftActionEvent.class, event -> page.open());
    }

}
