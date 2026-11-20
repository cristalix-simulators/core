package dev.matswuuu.simulator.visual.pickup;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.WorldItemPickupPayload;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.enginex.Enginex;

/**
 * Shows an {@link ItemPickupWorldElement} for every {@link WorldItemPickupPayload} the server sends.
 */
public final class ItemPickupWorldService implements Bean {

    private boolean active;

    @Override
    public void init() {
        active = true;
        MessageService.registerListener(
                WorldItemPickupPayload.class, WorldItemPickupPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> accept(payload))
        );
    }

    @Override
    public void destroy() {
        active = false;
    }

    private void accept(WorldItemPickupPayload payload) {
        if (!active || payload == null || payload.getPos() == null
                || payload.getItem() == null || payload.getAmount() == null
                || !payload.getAmount().greaterThan(BigNumber.ZERO)) {
            return;
        }
        ItemPickupWorldElement.show(MessageUtils.from(payload.getPos()), payload.getItem(), payload.getAmount());
    }

}
