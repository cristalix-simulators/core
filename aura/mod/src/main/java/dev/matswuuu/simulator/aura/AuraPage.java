package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.element.button.AbstractButton;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public class AuraPage extends SelectablePage<Aura> {

    private static final String PAGE_ID = "aura";
    private static final int MAX_SELECTED = 1;

    public AuraPage(InventoryMenu menu) {
        super(menu, PAGE_ID);
    }

    @Override
    protected List<Aura> sort(Collection<Aura> items) {
        List<Aura> sorted = new ArrayList<>(items);
        sorted.sort(Comparator
                .comparingInt(AuraPage::rarityOrder)
                .reversed()
                .thenComparing(Aura::getDisplayName, Comparator.nullsLast(String::compareTo)));
        return sorted;
    }

    private static int rarityOrder(Aura aura) {
        return aura.getRarity() == null ? -1 : aura.getRarity().ordinal();
    }

}
