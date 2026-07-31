package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.stream.Collectors;

public class AuraPage extends SelectablePage<Aura> {

    private static final String PAGE_ID = "aura";

    public AuraPage(InventoryMenu menu) {
        super(menu, PAGE_ID, "Ауры");
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_AURA)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("Здесь будут Ваши ауры");
    }

    @Override
    protected SelectableItemElement<Aura> createElement(Aura item) {
        return new SelectableItemElement<Aura>(this, item){
            @Override
            public SelectableItemElement<Aura> setItem(Aura item) {
                setSelected(item.isSelected());
                setLocked(item.isLocked());
                return super.setItem(item);
            }
        };
    }

    @Override
    protected List<Aura> sort(Collection<Aura> items) {
        return items.stream()
                .sorted(
                        Comparator.comparing(Aura::isSelected)
                                .reversed()
                                .thenComparing(Comparator.comparing(Aura::getRarity).reversed())
                )
                .collect(Collectors.toList());
    }

    @Override
    protected List<String> getFooterText() {
        return Arrays.asList("\uE3FE Надеть/Снять", "\uE3FF Удалить",   "\uE3FF + CTRL Заблокировать");
    }

}
