package dev.matswuuu.simulator.settings.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

@Slf4j
public class PlayerSettingsUpdatePayloadListener<T extends SimulatorPlayerSettings> implements PayloadListener<T> {

    private final PlayerSettingsService settingsService;
    private final Class<T> settingsType;

    public PlayerSettingsUpdatePayloadListener(PlayerSettingsService settingsService,
                                               Class<T> settingsType) {
        this.settingsService = settingsService;
        this.settingsType = settingsType;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:upd-settings";
    }

    @Override
    public @NotNull Class<T> getPayloadType() {
        return settingsType;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull SimulatorPlayerSettings settings) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        settingsService.applySettings(simulatorPlayer, settings);
        log.info("Updated player settings. playerId={}. newSettings={}", simulatorPlayer.getId(), settings);
    }

}
