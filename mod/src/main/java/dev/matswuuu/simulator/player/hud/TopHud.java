package dev.matswuuu.simulator.player.hud;

import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TopHud extends VerticalLayout {

    private final List<ValueElement<?>> valueElements = new ArrayList<>();

    public TopHud() {
        setSpacing(8);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenDebugInfoOpen(true);
        setSkipRenderWhenPlayerListOpen(true);
    }

    public TopHud addValueElements(ValueElement<?>... elements) {
        HorizontalLayout horizontalLayout = new HorizontalLayout()
                .setSpacing(8);
        for (ValueElement<?> element : elements) {
            horizontalLayout.addChild(element.asElement());
        }
        valueElements.addAll(Arrays.asList(elements));
        addChild(horizontalLayout);
        return this;
    }

    public void updateText(String id, String text) {
        valueElements.stream()
                .filter(element -> element.getId().equals(id))
                .findFirst()
                .ifPresent(element -> element.updateValue(text));
    }

}
