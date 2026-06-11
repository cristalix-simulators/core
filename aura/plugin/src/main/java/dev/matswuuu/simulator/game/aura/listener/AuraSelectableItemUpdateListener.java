package dev.matswuuu.simulator.game.aura.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.SelectableItemUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class AuraSelectableItemUpdateListener
        implements PayloadListener<SelectableItemUpdatePayload> {

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-upd-item";
    }

    @Override
    public @NotNull Class<SelectableItemUpdatePayload> getPayloadType() {
        return SelectableItemUpdatePayload.class;
    }

    @Override
    public void onMessage(@NotNull Player player, @NotNull SelectableItemUpdatePayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

    }

}
