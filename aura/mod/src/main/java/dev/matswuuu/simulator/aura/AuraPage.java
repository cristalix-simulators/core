package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AuraPage extends SelectablePage<Aura> {

    private static final String PAGE_ID = "aura";
    private static final int MAX_SELECTED = 1;

    public AuraPage(InventoryMenu menu) {
        super(menu, PAGE_ID);
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_AURA)
                .setSize(new V3(48, 48));
        iconElement.setTooltip("Ауры");
        emptyTextElement.setValue("Здесь будут Ваши ауры");
    }

    @Override
    protected List<Aura> sort(Collection<Aura> items) {
        return items.stream()
                .sorted(Comparator.comparing(Aura::getRarity).reversed())
                .collect(Collectors.toList());
    }

}
