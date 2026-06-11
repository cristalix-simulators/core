package dev.matswuuu.simulator.pet;

import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public class PetPage extends SelectablePage<Pet> {

    private static final String PAGE_ID = "pet";

    public PetPage(InventoryMenu menu) {
        super(menu, PAGE_ID);
        iconElement.getDisplay()
                .setTexture("")
                .setSize(new V3(48, 48))
                .setTooltip("Питомцы");
        emptyTextElement.setValue("У Вас нет питомцев");

        setDeletionEnabled(true);
        setLockEnabled(true);
    }

    @Override
    protected List<Pet> sort(Collection<Pet> items) {
        List<Pet> sorted = new ArrayList<>(items);
        sorted.sort(Comparator
                .comparingInt(PetPage::rarityOrder)
                .reversed()
                .thenComparing(Pet::getDisplayName, Comparator.nullsLast(String::compareTo)));
        return sorted;
    }

    private static int rarityOrder(Pet pet) {
        return pet.getRarity() == null ? -1 : pet.getRarity().ordinal();
    }

}
