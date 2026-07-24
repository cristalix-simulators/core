package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import lombok.Data;
import org.bukkit.entity.Entity;

import java.util.Collections;
import java.util.Map;

@Data
public class LootBox {

    private final LootBoxDefinition definition;
    private final WorldText worldText;
    private final Entity entity;

    public String getCurrency() {
        return definition.getCurrency();
    }

    public BigNumber getLowestPrice() {
        return definition.getPrice().firstEntry().getValue();
    }

    public BigNumber getPrice(int count) {
        BigNumber price = definition.getPrice().get(count);
        if (price == null) {
            throw new IllegalStateException("Loot box %s does not have configured price for count %s"
                    .formatted(definition.getId(), count));
        }
        return price;
    }

}
