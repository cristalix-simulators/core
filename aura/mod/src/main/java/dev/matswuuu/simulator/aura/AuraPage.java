package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.*;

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
            public void setItem(Aura item) {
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
