package dev.matswuuu.simulator.lootbox.event;

import dev.matswuuu.simulator.lootbox.element.RewardPreviewElement;
import gg.cristalix.enginex.event.ElementEvent;
import lombok.Getter;

@Getter
public class LootBoxBanItemEvent extends ElementEvent {

    private final boolean banned;

    public LootBoxBanItemEvent(RewardPreviewElement element, boolean banned) {
        super(element);
        this.banned = banned;
    }

}
