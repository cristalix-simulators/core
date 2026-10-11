package dev.matswuuu.simulator.element.confirmation;

import gg.cristalix.enginex.event.ElementEvent;
import lombok.Getter;

@Getter
public class ConfirmEvent extends ElementEvent {

    private final boolean confirmed;

    public ConfirmEvent(ConfirmationElement element, boolean confirmed) {
        super(element);
        this.confirmed = confirmed;
    }

}
