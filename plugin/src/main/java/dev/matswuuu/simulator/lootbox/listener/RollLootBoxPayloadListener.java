package dev.matswuuu.simulator.lootbox.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.lootbox.payload.RollLootBoxPayload;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletionException;

@Slf4j
public class RollLootBoxPayloadListener implements PayloadListener<RollLootBoxPayload> {

    private final LootBoxService lootBoxService;
    private final MenuService menuService;
    private final MessageService messageService;

    public RollLootBoxPayloadListener(LootBoxService lootBoxService,
                                      MenuService menuService,
                                      MessageService messageService) {
        this.lootBoxService = lootBoxService;
        this.menuService = menuService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:lb-roll-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RollLootBoxPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String lootBoxId = payload.getLootBoxId();
        int count = payload.getCount();
        SpeedRollOption.RollSpeed speed = payload.getSpeed();

        ServerLootBox lootBox = lootBoxService.getLootBox(lootBoxId).orElseThrow();
        lootBoxService.roll(simulatorPlayer, lootBox, count, speed)
                .thenCompose(rewards -> {
                    lootBoxService.giveRewards(simulatorPlayer, lootBox, rewards);
                    return lootBoxService.getPlayerData(simulatorPlayer, lootBox)
                            .thenAccept(playerData -> {
                                var response = new RollLootBoxPayload();
                                response.setLootBoxId(lootBoxId);
                                response.setCount(count);
                                response.setSpeed(speed);
                                response.setResult(rewards);
                                response.setUpdatedData(playerData);
                                messageService.send(player, "sim:lb-roll-res", response);
                            });
                })
                .exceptionally(e -> {
                    if (e instanceof CompletionException completionException &&
                            completionException.getCause() instanceof MenuException menuException) {
                        menuService.showError(simulatorPlayer, menuException.getMessage());
                    } else {
                        log.error("Unexpected error while rolling loot box for player {}", simulatorPlayer.getId(), e);
                    }
                    return null;
                });
    }

}
