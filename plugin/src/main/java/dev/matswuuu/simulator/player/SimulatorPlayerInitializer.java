package dev.matswuuu.simulator.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class SimulatorPlayerInitializer<T extends SimulatorPlayer> {

    protected final SimulatorWorldService worldService;
    protected final SimulatorPlayerService<?> playerService;
    protected final ResourcePackService resourcePackService;
    protected final StatService statService;
    protected final GameObjectService gameObjectService;
    protected final AuraService auraService;
    protected final PetService petService;
    protected final PlayerSettingsService settingsService;
    protected final VisualObjectService visualObjectService;
    protected final ConfigSupplier<GameResourceConfig> resourceConfig;

    protected SimulatorPlayerInitializer(SimulatorWorldService worldService,
                                         SimulatorPlayerService<?> playerService,
                                         ResourcePackService resourcePackService,
                                         StatService statService,
                                         GameObjectService gameObjectService,
                                         AuraService auraService,
                                         PetService petService,
                                         PlayerSettingsService settingsService,
                                         VisualObjectService visualObjectService,
                                         ConfigSupplier<GameResourceConfig> resourceConfig) {
        this.worldService = worldService;
        this.playerService = playerService;
        this.resourcePackService = resourcePackService;
        this.statService = statService;
        this.gameObjectService = gameObjectService;
        this.auraService = auraService;
        this.petService = petService;
        this.settingsService = settingsService;
        this.visualObjectService = visualObjectService;
        this.resourceConfig = resourceConfig;
    }

    public void initializeData(T simulatorPlayer) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        playerService.initializeInventory(playerInventory);

        statService.registerStats(simulatorPlayer);

        Map<String, Double> initialResources = resourceConfig.get().getInitialResources();
        for (GameResourceDefinition definition : gameObjectService.getAllDefinitions(GameResourceDefinition.class)) {
            String resourceName = definition.getName();
            if (simulatorPlayer.getResource(resourceName) == null) {
                GameResource resource = gameObjectService.create(definition);
                resource.setValue(new BigNumber(initialResources.getOrDefault(resourceName, 0D)));
                simulatorPlayer.addResource(resource);
            }
        }

        gameObjectService.normalize(simulatorPlayer.getResources().values());
        for (GameObject gameObject : simulatorPlayer.getInventory().getItems().values()) {
            gameObjectService.normalize(gameObject);
        }
    }

    public void initializePlayer(T simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        player.setHealth(player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.setGameMode(GameMode.ADVENTURE);

        worldService.teleport(simulatorPlayer, worldService.getStartingWorld());
        resourcePackService.setResourcePack(player);

        simulatorPlayer.getActiveAura()
                .ifPresent(activeAura -> auraService.setSelected(simulatorPlayer, activeAura, true));
        simulatorPlayer.getActivePets()
                .forEach(activePet -> petService.setSelected(simulatorPlayer, activePet, true));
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

        settingsService.updateSettings(simulatorPlayer, simulatorPlayer.getSettings());
    }

}
