package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.game.resource.GameResource;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import lombok.Setter;

import java.util.Collection;

public class BalanceLayout extends HorizontalLayout {

    @Setter
    private boolean preferTexture = true;

    public BalanceLayout() {
        setSpacing(10);
    }

    public void setBalance(Collection<GameResource> balance) {
        clearChildren();
        for (GameResource resource : balance) {
            CompoundDisplay display = new CompoundDisplay()
                    .apply(preferTexture ? resource.getTextureDisplay() : resource.getTextDisplay());
            Text text = new Text(resource.getFormattedValue());

            HorizontalLayout layout = new HorizontalLayout()
                    .setSpacing(8)
                    .addChild(display, text);
            addChild(layout);
        }
    }

}
