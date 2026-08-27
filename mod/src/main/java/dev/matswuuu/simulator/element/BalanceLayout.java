package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.resource.GameResource;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.Collection;

public class BalanceLayout extends HorizontalLayout {

    public BalanceLayout() {
        setSpacing(10);
    }

    public void setBalance(Collection<GameResource> balance) {
        clearChildren();
        for (GameResource resource : balance) {
            CompoundDisplay display = new CompoundDisplay()
                    .setSize(new V3(16, 16))
                    .apply(resource.getTextDisplay());
            Text text = new Text(resource.getFormattedValue());

            HorizontalLayout layout = new HorizontalLayout()
                    .setSpacing(8)
                    .addChild(display, text);
            Tooltip.add(layout, () -> Tooltip.update(resource));
            addChild(layout);
        }
    }

}
