package dev.matswuuu.simulator.lootbox.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.lootbox.payload.RollLootBoxPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

@Slf4j
public class RollLootBoxPayloadListener implements PayloadListener<RollLootBoxPayload> {

    private final LootBoxService lootBoxService;
    private final MessageService messageService;

    public RollLootBoxPayloadListener(LootBoxService lootBoxService,
                                      MessageService messageService) {
        this.lootBoxService = lootBoxService;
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

        lootBoxService.roll(simulatorPlayer, lootBoxId, count, speed)
                .thenCompose(rewards -> {
                    ServerLootBox lootBox = lootBoxService.getLootBox(lootBoxId).orElseThrow();
                    lootBoxService.giveRewards(simulatorPlayer, lootBox, rewards);

                    var response = new RollLootBoxPayload();
                    response.setLootBoxId(lootBoxId);
                    response.setCount(count);
                    response.setSpeed(speed);
                    response.setResult(rewards);
                    return lootBoxService.getPlayerData(simulatorPlayer, lootBox)
                            .thenAccept(playerData -> {
                                response.setUpdatedData(playerData);
                                messageService.send(player, "sim:lb-roll-res", response);
                            });
                })
                .exceptionally(e -> {
                    log.error("Unexpected error while rolling loot box for player {}", simulatorPlayer.getId(), e);
                    return null;
                });
    }

}
