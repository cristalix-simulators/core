package dev.matswuuu.simulator.pet;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.stream.Collectors;

public class PetPage extends SelectablePage<Pet> {

    private static final String PAGE_ID = "pet";

    public PetPage(InventoryMenu menu) {
        super(menu, PAGE_ID);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_PET)
                .setSize(new V3(48, 48));
        iconElement.setTooltip("Питомцы");
        emptyTextElement.setValue("Здесь будут Ваши питомцы");

        setDeletionEnabled(true);
        setLockEnabled(true);
    }

    @Override
    protected SelectableItemElement<Pet> createElement(Pet item) {
        return new SelectableItemElement<Pet>(this, item){
            @Override
            public SelectableItemElement<Pet> setItem(Pet item) {
                setSelected(item.isSelected());
                setLocked(item.isLocked());
                return super.setItem(item);
            }
        };
    }

    @Override
    protected List<Pet> sort(Collection<Pet> items) {
        return items.stream()
                .sorted(
                        Comparator.comparing(Pet::isSelected)
                                .reversed()
                                .thenComparing(Comparator.comparing(Pet::getRarity).reversed())
                )
                .collect(Collectors.toList());
    }

    @Override
    protected List<String> getFooterText() {
        return Arrays.asList("\uE3FE Надеть/Снять", "\uE3FF Удалить",   "\uE3FF + CTRL Заблокировать");
    }

}
