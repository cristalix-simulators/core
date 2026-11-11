package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;

import java.util.function.Function;

public class ExternalPage extends InventoryPage {

    public static final Function<InventoryMenu, ExternalPage> BATTLE_PASS = menu -> {
        ExternalPage page = new ExternalPage(menu,
                () -> Enginex.getChat().sendChatMessage("/bp"));

        PageIconElement iconElement = new PageIconElement(SimulatorI18n.of(SimulatorI18n.MENU_BATTLE_PASS), page);
        iconElement.setButtonColor(AbstractMenu.EXTERNAL_PAGE_ICON);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_BATTLE_PASS)
                .setSize(new V3(48, 48));
        page.setIconElement(iconElement);

        return page;
    };

    public static final Function<InventoryMenu, ExternalPage> RANK = menu -> {
        ExternalPage page = new ExternalPage(menu,
                () -> Enginex.getChat().sendChatMessage("/rank"));

        PageIconElement iconElement = new PageIconElement(SimulatorI18n.of(SimulatorI18n.MENU_RANK), page);
        iconElement.setButtonColor(AbstractMenu.EXTERNAL_PAGE_ICON);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_RANK)
                .setSize(new V3(48, 48));
        page.setIconElement(iconElement);

        return page;
    };

    private final Runnable onOpen;

    public ExternalPage(InventoryMenu menu, Runnable onOpen) {
        super(menu);
        this.onOpen = onOpen;
    }

    @Override
    public void open() {
        onOpen.run();
    }

}
