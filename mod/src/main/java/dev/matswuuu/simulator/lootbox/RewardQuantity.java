package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.experimental.UtilityClass;

@UtilityClass
class RewardQuantity {

    void addTo(AbstractElement<?> element, LootBoxReward reward) {
        BigNumber quantity = reward.getQuantity();
        if (quantity == null || !quantity.greaterThan(new BigNumber(1))) return;

        element.addChild(new Text("x" + quantity.getFormatted())
                .setPos(new V3(-6, 6))
                .setOriginAndAlign(Relative.TOP_RIGHT));
    }

}
