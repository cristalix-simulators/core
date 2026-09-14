package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
        playerService.getResources(simulatorPlayer, Set.of("rezonit"))
                .whenComplete((resources, throwable) -> {
                    if (throwable != null) {
                        log.error("Failed to get player resources", throwable);
                        return;
                    }

                    Map<String, String> categories = new HashMap<>();
                    for (String type : machine.getObjectTypes()) {
                        categories.put(type, type);
                    }

                    Optional<AwakeningProtectionCatalyst> catalyst = Optional.empty();
                    Optional<String> catalystName = awakeningService.getProtectionCatalystName();
                    if (catalystName.isPresent()) {
                        catalyst = simulatorPlayer.getInventory().getItem(catalystName.get());
                    }

                    var payload = new AwakeningMenuPayload();
                    payload.setMachineId(machineId);
                    payload.setCategories(categories);
                    payload.setBalance(resources.values());
                    payload.setRezonitPrice(machine.getRezonitPrice());
                    payload.setCatalyst(catalyst.orElse(null));
                    messageService.send(simulatorPlayer.getPlayer(), AwakeningMenuPayload.OPEN_MENU, payload);
                });
    }

}
