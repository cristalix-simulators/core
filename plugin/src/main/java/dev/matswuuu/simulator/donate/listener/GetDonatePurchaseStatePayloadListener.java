package dev.matswuuu.simulator.donate.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.donate.payload.GetDonatePurchaseStatePayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class GetDonatePurchaseStatePayloadListener implements PayloadListener<GetDonatePurchaseStatePayload> {

    private final MessageService messageService;

    public GetDonatePurchaseStatePayloadListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return GetDonatePurchaseStatePayload.REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull GetDonatePurchaseStatePayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String productId = payload.getProductId();
        int totalBought = simulatorPlayer.getPurchasedDonate().getOrDefault(productId, 0);

        var response = new GetDonatePurchaseStatePayload(productId, totalBought);
        messageService.send(player, GetDonatePurchaseStatePayload.RESPONSE, response);
    }

}
