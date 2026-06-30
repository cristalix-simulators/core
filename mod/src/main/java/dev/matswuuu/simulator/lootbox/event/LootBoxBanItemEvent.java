package dev.matswuuu.simulator.lootbox.event;

import dev.matswuuu.simulator.lootbox.element.PreviewElement;
import gg.cristalix.enginex.event.ElementEvent;
import lombok.Getter;

@Getter
public class LootBoxBanItemEvent extends ElementEvent {

    private final boolean banned;

    public LootBoxBanItemEvent(PreviewElement element, boolean banned) {
        super(element);
        this.banned = banned;
    }

}
