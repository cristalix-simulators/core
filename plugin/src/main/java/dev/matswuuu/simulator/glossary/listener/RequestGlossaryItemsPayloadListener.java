package dev.matswuuu.simulator.glossary.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.glossary.GlossaryMenu;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class RequestGlossaryItemsPayloadListener implements PayloadListener<GlossaryMenuPayload> {

    private final GlossaryMenu glossaryMenu;

    public RequestGlossaryItemsPayloadListener(GlossaryMenu glossaryMenu) {
        this.glossaryMenu = glossaryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return GlossaryMenuPayload.REQUEST_GLOSSARY_MENU;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull GlossaryMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        glossaryMenu.loadItems(simulatorPlayer, payload);
    }

}