package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;

public class ResourceLayout extends HorizontalLayout {

    public ResourceLayout() {
        setSpacing(10);
    }

    private AbstractElement<?> getEntry(GameResource resource,
                                        Color textColor) {
        TextDisplay textDisplay = resource.getTextDisplay();
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(16, 16))
                .apply(textDisplay != null && textDisplay.isValid() ? textDisplay : resource.getDisplay());
        Text text = new Text(resource.getFormattedValue());
        if (textColor != null) {
            text.setColor(textColor);
        }

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(8)
                .addChild(display, text);
        Tooltip.add(layout, () -> Tooltip.update(resource));
        return layout;
    }

    public void setResources(Collection<GameResource> resources) {
        clearChildren();
        addChild(resources.stream()
                .map(resource -> getEntry(resource, null))
                .toArray(AbstractElement[]::new));
    }

    public void setResources(Collection<GameResource> requiredResources,
                             Collection<GameResource> resources) {
        clearChildren();
        for (GameResource requiredResource : requiredResources) {
            GameResource resource = resources.stream()
                    .filter(v -> v.getName().equals(requiredResource.getName()))
                    .findFirst()
                    .orElse(null);
            boolean enough = resource != null
                    && resource.getValue().greaterThanOrEqual(requiredResource.getValue());
            addChild(getEntry(requiredResource, enough ? null : AbstractMenu.DANGER_HOVER));
        }
    }

}
