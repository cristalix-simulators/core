package dev.matswuuu.simulator.visual.donate.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.donate.ClickDonateButtonPayload;
import dev.matswuuu.simulator.visual.donate.DonateButton;
import dev.matswuuu.simulator.visual.donate.DonateButtonManager;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class ClickDonateButtonPayloadListener
        implements PayloadListener<ClickDonateButtonPayload> {

    private final DonateButtonManager donateButtonManager;

    public ClickDonateButtonPayloadListener(DonateButtonManager donateButtonManager) {
        this.donateButtonManager = donateButtonManager;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:click-donate";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull ClickDonateButtonPayload payload) {
        DonateButton donateButton = donateButtonManager.getButton(payload.getButtonId())
                .orElseThrow(() -> new IllegalStateException("Donate button not found"));
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        donateButton.click(simulatorPlayer);
    }

}
