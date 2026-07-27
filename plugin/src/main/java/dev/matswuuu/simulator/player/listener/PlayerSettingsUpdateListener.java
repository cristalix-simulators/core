package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class PlayerSettingsUpdateListener implements PayloadListener<SimulatorPlayerSettings> {

    @Override
    public @NotNull String getChannel() {
        return "sim:upd-settings";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull SimulatorPlayerSettings settings) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayer.setSettings(settings);
    }

}
