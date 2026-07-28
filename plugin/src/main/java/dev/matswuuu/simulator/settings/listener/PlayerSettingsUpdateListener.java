package dev.matswuuu.simulator.settings.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class PlayerSettingsUpdateListener implements PayloadListener<SimulatorPlayerSettings> {

    private final PlayerSettingsService settingsService;

    public PlayerSettingsUpdateListener(PlayerSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:upd-settings";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull SimulatorPlayerSettings settings) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        settingsService.updateSettings(simulatorPlayer, settings);
    }

}
