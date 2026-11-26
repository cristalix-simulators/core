package dev.matswuuu.simulator.donate.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.donate.payload.RequestDonateProductPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

@Slf4j
public class RequestDonateProductPayloadListener implements PayloadListener<RequestDonateProductPayload> {

    private final DonateService donateService;
    private final MessageService messageService;

    public RequestDonateProductPayloadListener(DonateService donateService,
                                               MessageService messageService) {
        this.donateService = donateService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:req-don-prod";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestDonateProductPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String productId = payload.getProductId();
        int count = payload.getCount();

        PurchaseStatus status = donateService.getBundlePurchaseStatus(simulatorPlayer, productId, count);
        donateService.getBalance(simulatorPlayer)
                .thenAccept(balanceData -> {
                    DonateProductProperties product = donateService.requireProduct(productId);
                    int balance = product.isAllowBonuses()
                            ? balanceData.getCrystals() + balanceData.getCoins()
                            : balanceData.getCrystals();

                    var response = new RequestDonateProductPayload(productId, count);
                    response.setDisplayName(product.getHumanDescription(count));
                    response.setPrice(product.getPrice(count));
                    response.setDiscount(donateService.getDiscount(simulatorPlayer));
                    response.setPlayerBalance(balance);
                    response.setDisplay(product.getDisplay());
                    response.setUnavailableReason(status.errorMessage());
                    messageService.send(player, "sim:res-don-prod", response);
                })
                .exceptionally(e -> {
                    log.error("Unexpected error occurred while retrieving player's balance data", e);
                    return null;
                });
    }

}
