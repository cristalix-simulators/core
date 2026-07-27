package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class PlayerSettingsRequestListener implements PayloadListener<Void> {

    private final MessageService messageService;

    public PlayerSettingsRequestListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:pla-set-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull Void payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        messageService.send(player, "sim:pla-set-res", simulatorPlayer.getSettings());
    }

}
