package dev.matswuuu.simulator.donate.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.payload.BuyDonateProductPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

@Slf4j
public class BuyDonateProductPayloadListener implements PayloadListener<BuyDonateProductPayload> {

    private final DonateService donateService;
    private final MessageService messageService;

    public BuyDonateProductPayloadListener(DonateService donateService,
                                           MessageService messageService) {
        this.donateService = donateService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:donate-buy";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull BuyDonateProductPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String productId = payload.getProductId();
        int count = payload.getCount();
        donateService.proceedPurchase(simulatorPlayer, productId, count)
                .thenAccept(result -> {
                    var response = new BuyDonateProductPayload(productId, count);
                    response.setErrorMessage(result.getErrorMessage());
                    messageService.send(player, "sim:donate-buy-r", response);
                })
                .exceptionally(e -> {
                    log.error("Unexpected error occurred while proceeding purchase", e);
                    return null;
                });
    }

}
