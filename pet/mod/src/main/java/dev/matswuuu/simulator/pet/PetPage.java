package dev.matswuuu.simulator.pet;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.*;

public class PetPage extends SelectablePage<Pet> {

    private static final String PAGE_ID = "pet";

    public PetPage(InventoryMenu menu) {
        super(menu, PAGE_ID, "Питомцы");
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_PET)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("Здесь будут Ваши питомцы");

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
        return Arrays.asList("\uE3FE Надеть/Снять", "\uE3FF Удалить",   "\uE3FF + CTRL Заблокировать");
    }

}
