package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class AwakeningMenu {

    private final AwakeningService awakeningService;
    private final SimulatorPlayerService<?> playerService;
    private final MessageService messageService;

    public AwakeningMenu(AwakeningService awakeningService,
                         SimulatorPlayerService<?> playerService,
                         MessageService messageService) {
        this.awakeningService = awakeningService;
        this.playerService = playerService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer, String machineId) {
        AwakeningMachine machine = awakeningService.getMachine(machineId)
                .orElseThrow(() -> new IllegalStateException("AwakeningMachine not found for: %s".formatted(machineId)));
        Map<String, Integer> paymentResources = machine.getPaymentResources();

        playerService.getResources(simulatorPlayer, paymentResources.keySet())
                .whenComplete((resources, throwable) -> {
                    if (throwable != null) {
                        log.error("Failed to get player resources", throwable);
                        return;
                    }

                    Map<String, String> categories = new HashMap<>();
                    for (String type : machine.getObjectTypes()) {
                        categories.put(type, type);
                    }

                    var payload = new AwakeningMenuPayload();
                    payload.setMachineId(machineId);
                    payload.setCategories(categories);
                    payload.setBalance(resources.values());
                    payload.setRezonitPrice(paymentResources.get("rezonit"));
                    payload.setDonateId(machine.getDonateId());
                    messageService.send(simulatorPlayer.getPlayer(), AwakeningMenuPayload.OPEN_MENU, payload);
                });
    }

}
