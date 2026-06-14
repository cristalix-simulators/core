package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class SimulatorPlayerInitializer<T extends SimulatorPlayer> {

    private final SimulatorWorldService worldService;
    private final ResourcePackService resourcePackService;
    private final GameObjectService gameObjectService;
    private final AuraService auraService;
    private final VisualObjectService visualObjectService;

    protected SimulatorPlayerInitializer(SimulatorWorldService worldService,
                                         ResourcePackService resourcePackService,
                                         GameObjectService gameObjectService,
                                         AuraService auraService,
                                         VisualObjectService visualObjectService) {
        this.worldService = worldService;
        this.resourcePackService = resourcePackService;
        this.gameObjectService = gameObjectService;
        this.auraService = auraService;
        this.visualObjectService = visualObjectService;
    }

    public void initializeData(T simulatorPlayer) {
        for (GameResourceDefinition definition : gameObjectService.getAllProperties(GameResourceDefinition.class)) {
            String resourceName = definition.getName();
            if (simulatorPlayer.getResource(resourceName) == null) {
                GameResource resource = gameObjectService.create(definition);
                simulatorPlayer.addResource(resource);
            }
        }
    }

    public void initializePlayer(T simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        worldService.teleport(simulatorPlayer, worldService.getStartingWorld());
        resourcePackService.setResourcePack(player);

        simulatorPlayer.getActiveAura()
                .ifPresent(activeAura -> auraService.setSelected(simulatorPlayer, activeAura, true));
    }

    public void initializeMods(T simulatorPlayer) {
        simulatorPlayer.setModsLoaded(true);
        Player player = simulatorPlayer.getPlayer();

        Collection<WorldVisualObject> viewedObjects = visualObjectService.getWorldObjects(simulatorPlayer);
        visualObjectService.removeViewers(Set.of(simulatorPlayer), viewedObjects);

        Set<WorldVisualObject> visualObjects = WorldVisualObject.getVisibleChunks(player).stream()
                .flatMap(chunk -> visualObjectService.getWorldObjects(chunk, simulatorPlayer).stream())
                .collect(Collectors.toSet());
        visualObjectService.addViewers(Set.of(simulatorPlayer), visualObjects);
    }

}
