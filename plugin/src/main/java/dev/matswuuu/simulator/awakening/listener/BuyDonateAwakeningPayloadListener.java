package dev.matswuuu.simulator.awakening.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.awakening.Awakened;
import dev.matswuuu.simulator.awakening.AwakeningDonateProcessor;
import dev.matswuuu.simulator.awakening.AwakeningMenuPayload;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.payload.BuyDonateProductPayload;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

@Slf4j
public class BuyDonateAwakeningPayloadListener implements PayloadListener<AwakeningMenuPayload> {

    private final AwakeningService awakeningService;
    private final DonateService donateService;
    private final MessageService messageService;

    public BuyDonateAwakeningPayloadListener(AwakeningService awakeningService,
                                             DonateService donateService,
                                             MessageService messageService) {
        this.awakeningService = awakeningService;
        this.donateService = donateService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AwakeningMenuPayload.DONATE_PURCHASE_REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull AwakeningMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String machineId = payload.getMachineId();
        AwakeningMachine awakeningMachine = awakeningService.getMachine(machineId)
                .orElseThrow(() -> new IllegalStateException("No AwakeningMachine found for: %s".formatted(machineId)));
        UUID itemId = payload.getItemId();
        var gameObject = simulatorPlayer.getInventory().<IdentifiableGameObject>getItem(itemId)
                .orElseThrow(() -> new IllegalStateException("No item found for: %s".formatted(itemId)));

        String productId = awakeningMachine.getDonateId();
        var awakeningData = new AwakeningDonateProcessor.AwakeningData(awakeningMachine, (Awakened) gameObject);
        donateService.proceedPurchase(simulatorPlayer, productId, 1, awakeningData)
                .thenAccept(result -> {
                    var response = new BuyDonateProductPayload(productId, 1);
                    response.setErrorMessage(result.getErrorMessage());
                    messageService.send(player, "sim:donate-buy-r", response);
                });
    }

}
