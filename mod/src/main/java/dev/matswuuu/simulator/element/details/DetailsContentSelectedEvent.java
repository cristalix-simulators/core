package dev.matswuuu.simulator.element.details;

import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.ElementEvent;
import lombok.Getter;

@Getter
public class DetailsContentSelectedEvent extends ElementEvent {

    private final boolean selected;

    public DetailsContentSelectedEvent(AbstractElement<?> element, boolean selected) {
        super(element);
        this.selected = selected;
    }

}
