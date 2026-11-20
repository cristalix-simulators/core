package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.*;

public class AuraPage extends SelectablePage<Aura> {

    private static final String PAGE_ID = "aura";

    public AuraPage(InventoryMenu menu) {
        super(menu, PAGE_ID, SimulatorI18n.of(SimulatorI18n.INVENTORY_AURA_PAGE));
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_AURA)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue(SimulatorI18n.of(SimulatorI18n.INVENTORY_AURA_EMPTY));
    }

    @Override
    protected SelectableItemElement<Aura> createElement(Aura item) {
        return new SelectableItemElement<Aura>(this, item){
            @Override
            public void setItem(Aura item) {
                super.setItem(item);
                setSelected(item.isSelected());
                setLocked(item.isLocked());
            }
        };
    }

    @Override
    protected List<String> getFooterText() {
        return Arrays.asList(
                SimulatorI18n.of(SimulatorI18n.INVENTORY_FOOTER_EQUIP),
                SimulatorI18n.of(SimulatorI18n.INVENTORY_FOOTER_DELETE),
                SimulatorI18n.of(SimulatorI18n.INVENTORY_FOOTER_LOCK)
        );
    }

}
