package dev.matswuuu.simulator.awakening.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.awakening.AwakeningMenuPayload;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class AwakeningItemSelectListener implements PayloadListener<AwakeningMenuPayload> {

    private final AwakeningService awakeningService;

    public AwakeningItemSelectListener(AwakeningService awakeningService) {
        this.awakeningService = awakeningService;
    }

    @Override
    public @NotNull String getChannel() {
        return AwakeningMenuPayload.SELECT_ITEM;
    }

    @Override
    public void onMessage(@NotNull Player player, AwakeningMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        var gameObject = inventory.<IdentifiableGameObject>getItem(payload.getItemId())
                .orElseThrow(() -> new IllegalStateException("IdentifiableGameObject with ID %s not found".formatted(payload.getItemId())));
        awakeningService.awake(simulatorPlayer, gameObject);
    }

}
