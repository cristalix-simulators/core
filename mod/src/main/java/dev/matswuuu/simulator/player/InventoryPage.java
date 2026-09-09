package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.element.LoadingContainer;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.Collections;
import java.util.List;

public abstract class InventoryPage extends LoadingContainer {

    protected final InventoryMenu menu;
    @Setter
    @Getter
    protected PageIconElement iconElement;

    public InventoryPage(InventoryMenu menu) {
        this.menu = menu;
        setSize(new V3(716 - 28, 552 - 28));
        setEnabled(false);
    }

    protected List<String> getFooterText() {
        return Collections.emptyList();
    }

    public void open() {
        InventoryPage activePage = menu.getActivePage();
        if (activePage != null) {
            activePage.close();
        }

        iconElement.setActiveInstant(false);
        setEnabled(true);
        menu.setActivePage(this);
        menu.setHeader(iconElement.getDisplayName());
        menu.setFooter(getFooterText());
    }

    public void close() {
        iconElement.setActiveInstant(true);
        setEnabled(false);
        menu.setActivePage(null);
    }

}
