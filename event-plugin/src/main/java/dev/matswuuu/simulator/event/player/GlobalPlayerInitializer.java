package dev.matswuuu.simulator.event.player;

import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import org.bukkit.entity.Player;

public abstract class GlobalPlayerInitializer {

    private final ResourcePackService resourcePackService;

    protected GlobalPlayerInitializer(ResourcePackService resourcePackService) {
        this.resourcePackService = resourcePackService;
    }

    public void initializePlayer(Player player) {
        resourcePackService.setResourcePack(player);
    }

    public void initializeMods(Player player) {
    }

}
