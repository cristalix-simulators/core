package dev.matswuuu.simulator.pet;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.*;

public class PetPage extends SelectablePage<Pet> {

    private static final String PAGE_ID = "pet";

    public PetPage(InventoryMenu menu) {
        super(menu, PAGE_ID, SimulatorI18n.of(SimulatorI18n.INVENTORY_PET_PAGE));
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_PET)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue(SimulatorI18n.of(SimulatorI18n.INVENTORY_PET_EMPTY));

        setDeletionEnabled(true);
        setLockEnabled(true);
        setSortSettingsEnabled(true);
    }

    @Override
    protected SelectableItemElement<Pet> createElement(Pet item) {
        return new SelectableItemElement<Pet>(this, item){
            @Override
            public void setItem(Pet item) {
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
