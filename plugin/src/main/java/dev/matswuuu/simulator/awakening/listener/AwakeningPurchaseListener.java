package dev.matswuuu.simulator.awakening.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.awakening.Awakened;
import dev.matswuuu.simulator.awakening.AwakeningMenuPayload;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class AwakeningPurchaseListener implements PayloadListener<AwakeningMenuPayload> {

    private final AwakeningService awakeningService;
    private final SimulatorPlayerService<?> playerService;
    private final MenuService menuService;
    private final MessageService messageService;

    public AwakeningPurchaseListener(AwakeningService awakeningService,
                                     SimulatorPlayerService<?> playerService,
                                     MenuService menuService,
                                     MessageService messageService) {
        this.awakeningService = awakeningService;
        this.playerService = playerService;
        this.menuService = menuService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AwakeningMenuPayload.PURCHASE_REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, AwakeningMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        var gameObject = inventory.getItem(payload.getItemId())
                .orElseThrow(() -> new IllegalStateException("IdentifiableGameObject with ID %s not found".formatted(payload.getItemId())));
        String machineId = payload.getMachineId();
        AwakeningMachine awakeningMachine = awakeningService.getMachine(machineId)
                .orElseThrow(() -> new IllegalStateException("No AwakeningMachine found for: %s".formatted(machineId)));

        int rezonit = awakeningMachine.getPaymentResources().get("rezonit");
        Map<String, Integer> items = Map.of("rezonit", rezonit);
        if (playerService.hasEnoughItems(simulatorPlayer, items)) {
            menuService.showError(simulatorPlayer, "Недостаточно ресурсов! Необходимо: §a%s§r!".formatted(rezonit));
            return;
        }

        playerService.takeItems(simulatorPlayer, items);
        awakeningService.awake(simulatorPlayer, awakeningMachine, (Awakened) gameObject);

        var response = new AwakeningMenuPayload();
        response.setErrorMessage(null);
        messageService.send(player, AwakeningMenuPayload.DONATE_PURCHASE_REQUEST, response);
    }

}
