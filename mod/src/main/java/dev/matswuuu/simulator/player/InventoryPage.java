package dev.matswuuu.simulator.player;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.LoadingContainer;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.scrollview.AbstractScrollView;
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
