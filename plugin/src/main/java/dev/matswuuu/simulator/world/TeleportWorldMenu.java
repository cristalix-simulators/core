package dev.matswuuu.simulator.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.simulator.world.payload.OpenTeleportWorldMenuPayload;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;
import java.util.stream.Collectors;

public class TeleportWorldMenu {

    private final SimulatorWorldService worldService;
    private final MessageService messageService;

    public TeleportWorldMenu(SimulatorWorldService worldService,
                             MessageService messageService) {
        this.worldService = worldService;
        this.messageService = messageService;
    }
    public void open(SimulatorPlayer simulatorPlayer) {
        var worlds = worldService.getWorlds().stream()
                .map(simulatorWorld -> {
                    var worldData = new OpenTeleportWorldMenuPayload.WorldData();
                    worldData.setId(simulatorWorld.getId());
                    worldData.setDisplayName(simulatorWorld.getDisplayName());
                    worldData.setDescription(simulatorWorld.getDescription());
                    worldData.setPreviewTexture(simulatorWorld.getPreviewTexture());
                    worldData.setAvailable(worldService.isAvailable(simulatorPlayer, simulatorWorld));
                    return worldData;
                })
                .toList();

        var payload = new OpenTeleportWorldMenuPayload(worlds);
        messageService.send(simulatorPlayer.getPlayer(), "sim:world-open-menu", payload);
    }

}
