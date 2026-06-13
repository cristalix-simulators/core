package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.entity.Player;

import java.util.Set;

public abstract class SimulatorPlayerInitializer<T extends SimulatorPlayer> {

    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final AuraService auraService;
    private final VisualObjectService visualObjectService;

    protected SimulatorPlayerInitializer(SimulatorWorldService worldService,
                                         GameObjectService gameObjectService,
                                         AuraService auraService,
                                         VisualObjectService visualObjectService) {
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.auraService = auraService;
        this.visualObjectService = visualObjectService;
    }

    public void initializeData(T simulatorPlayer) {

    }

    public void initializePlayer(T simulatorPlayer) {
        worldService.teleport(simulatorPlayer, worldService.getStartingWorld());

        simulatorPlayer.getActiveAura()
                .ifPresent(activeAura -> auraService.setSelected(simulatorPlayer, activeAura, true));
    }

    public void initializeMods(T simulatorPlayer) {
        var viewedObjects = visualObjectService.getWorldObjects(simulatorPlayer);
        visualObjectService.removeViewers(Set.of(simulatorPlayer), viewedObjects);

        System.out.println(viewedObjects);
        visualObjectService.addViewers(Set.of(simulatorPlayer), viewedObjects);
    }

}
