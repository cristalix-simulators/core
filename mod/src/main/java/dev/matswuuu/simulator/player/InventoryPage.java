package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.element.LoadingContainer;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public abstract class InventoryPage extends LoadingContainer {

    protected final InventoryMenu menu;
    @Getter
    protected PageIconElement iconElement;

    public InventoryPage(InventoryMenu menu) {
        this.menu = menu;
        setSize(new V3(716 - 28, 552 - 28));
        setEnabled(false);
    }

    public void open() {
        InventoryPage activePage = menu.getActivePage();
        if (activePage != null) {
            activePage.close();
        }

        iconElement.setActiveInstant(false);
        setEnabled(true);
        menu.setActivePage(this);
    }

    public void close() {
        iconElement.setActiveInstant(true);
        setEnabled(false);
        menu.setActivePage(null);
    }

}
