package dev.matswuuu.simulator.rebirth.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.RebirthService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class PlayerRebornPayloadListener implements PayloadListener<Void> {

    private final RebirthService rebirthService;

    public PlayerRebornPayloadListener(RebirthService rebirthService) {
        this.rebirthService = rebirthService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:reborn";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull Void payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        rebirthService.reborn(simulatorPlayer);
    }

}
