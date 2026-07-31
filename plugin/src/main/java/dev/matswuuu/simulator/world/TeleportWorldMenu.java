package dev.matswuuu.simulator.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.simulator.world.payload.OpenTeleportWorldMenuPayload;

public class TeleportWorldMenu {

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<WorldConfig> worldConfig;
    private final MessageService messageService;
    private final MenuService menuService;

    public TeleportWorldMenu(SimulatorWorldService worldService,
                             ConfigSupplier<WorldConfig> worldConfig,
                             MessageService messageService,
                             MenuService menuService) {
        this.worldService = worldService;
        this.worldConfig = worldConfig;
        this.messageService = messageService;
        this.menuService = menuService;
    }
    public void open(SimulatorPlayer simulatorPlayer) {
        var worlds = worldService.getWorlds().stream()
                .map(world -> {
                    var worldData = new OpenTeleportWorldMenuPayload.WorldData();
                    worldData.setId(world.getId());
                    worldData.setDisplayName(world.getDisplayName());
                    worldData.setDescription(world.getDescription());
                    worldData.setPreviewTexture(world.getPreviewTexture());
                    return worldData;
                })
                .toList();

        var payload = new OpenTeleportWorldMenuPayload(worlds);
        messageService.send(simulatorPlayer.getPlayer(), "sim:world-open-menu", payload);
    }

    public void teleport(SimulatorPlayer simulatorPlayer, String worldId) {
        worldService.getWorld(worldId)
                .ifPresentOrElse(
                        world -> worldService.teleport(simulatorPlayer, world),
                        () -> menuService.showError(simulatorPlayer, "Локация не найдена")
                );
    }

}
