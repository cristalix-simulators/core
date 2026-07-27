package dev.matswuuu.simulator.game.aura.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class RequestLoadItemsAuraPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private static final int BATCH_SIZE = 100;

    private final MessageService messageService;

    public RequestLoadItemsAuraPayloadListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!"aura".equals(payload.getPageId())) return;

        AuraPlayer simulatorPlayer = player.getBungeePlayer();
        List<Aura> auras = simulatorPlayer.getAuras();
        payload.setMaxSelected(1);
        payload.setCount(auras.size());
        payload.setItems(auras.subList(Math.max(0, payload.getOffset() - 1), Math.min(auras.size(), payload.getOffset() + BATCH_SIZE)));
        messageService.send(player, "sim:inv-items-res", payload);
    }

}
