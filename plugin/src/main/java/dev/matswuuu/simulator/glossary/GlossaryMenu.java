package dev.matswuuu.simulator.glossary;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

import java.util.*;
import java.util.stream.Collectors;

public class GlossaryMenu {

    private static final String PET_CATEGORY = "pet";
    private static final String AURA_CATEGORY = "aura";
    private static final int PAGE_SIZE = 50;

    private final GameObjectService gameObjectService;
    private final SimulatorWorldService worldService;
    private final MessageService messageService;
    private final GlossaryService glossaryService;

    public GlossaryMenu(GameObjectService gameObjectService,
                        SimulatorWorldService worldService,
                        MessageService messageService,
                        GlossaryService glossaryService) {
        this.gameObjectService = gameObjectService;
        this.worldService = worldService;
        this.messageService = messageService;
        this.glossaryService = glossaryService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        open(simulatorPlayer, null, null);
    }

    /**
     * Opens the menu on {@code category} with {@code objectName} selected. A {@code null} category
     * opens the first one, and a {@code null} object selects the first available object.
     */
    public void open(SimulatorPlayer simulatorPlayer, String category, String objectName) {
        Map<String, String> categories = glossaryService.getCategories().values().stream()
                .collect(Collectors.toMap(
                        GlossaryCategory::id,
                        GlossaryCategory::displayName,
                        (a, _) -> a,
                        LinkedHashMap::new
                ));

        GlossaryMenuPayload payload = new GlossaryMenuPayload();
        payload.setCategories(categories);
        payload.setCategory(category);
        payload.setSelectedObject(objectName);
        messageService.send(simulatorPlayer.getPlayer(), GlossaryMenuPayload.OPEN_GLOSSARY_MENU, payload);
    }

    public void loadItems(SimulatorPlayer simulatorPlayer, GlossaryMenuPayload payload) {
        String category = payload.getCategory();

        GlossaryMenuPayload response = new GlossaryMenuPayload();
        response.setTotal(countItems(category));
        response.setObjects(buildItems(simulatorPlayer, category, payload.getOffset()));
        messageService.send(simulatorPlayer.getPlayer(), GlossaryMenuPayload.RESPONSE_GLOSSARY_MENU, response);
    }

    public List<ObjectData> buildItems(SimulatorPlayer simulatorPlayer, String category, int offset) {
        var definitions = getCategoryDefinitions(category).stream()
                .sorted(Comparator.comparingInt(this::worldIndex).thenComparingInt(this::rarityOrdinal))
                .toList();

        List<ObjectData> batch = new ArrayList<>();
        for (GameObjectDefinition<?> definition : LazyLoadingUtils.getBatch(definitions, PAGE_SIZE, offset)) {
            batch.add(buildObjectData(simulatorPlayer, definition));
        }
        return batch;
    }

    public int countItems(String category) {
        return getCategoryDefinitions(category).size();
    }

    private ObjectData buildObjectData(SimulatorPlayer simulatorPlayer, GameObjectDefinition<?> definition) {
        String name = definition.getName();
        GlossaryObjectDetails details = glossaryService.getDetails(name)
                .orElseThrow(() -> new IllegalStateException("None of GlossaryDetailsProvider gave details for: %s".formatted(name)));
        Optional<SimulatorWorld> simulatorWorld = worldService.getWorld(details.getWorldId());

        ObjectData data = new ObjectData();
        data.setName(name);
        data.setDisplayName(definition.getDisplayName());
        data.setDisplay(definition.getDisplay());
        data.setRarity(definition instanceof HasRarityDefinition
                ? ((HasRarityDefinition) definition).getRarity() : null);
        data.setStats(definition instanceof HasStatsDefinition
                ? ((HasStatsDefinition) definition).getStats() : null);
        data.setLocation(simulatorWorld.map(SimulatorWorld::getDisplayName).orElse(""));
        data.setAvailable(isAvailable(simulatorPlayer, definition));
        return data;
    }

    private Collection<? extends GameObjectDefinition<?>> getCategoryDefinitions(String category) {
        GlossaryCategory glossaryCategory = glossaryService.getCategories().get(category);
        return gameObjectService.getAllDefinitions(glossaryCategory.definitionClass());
    }

    private boolean isAvailable(SimulatorPlayer simulatorPlayer,
                                GameObjectDefinition<?> definition) {
        return glossaryService.getDetails(definition.getName())
                .flatMap(details -> worldService.getWorld(details.getWorldId()))
                .map(world -> worldService.isAvailable(simulatorPlayer, world))
                .orElse(false);
    }

    private int worldIndex(GameObjectDefinition<?> definition) {
        return glossaryService.getDetails(definition.getName())
                .flatMap(details -> worldService.getWorld(details.getWorldId()))
                .map(SimulatorWorld::getIndex)
                .orElse(Integer.MAX_VALUE);
    }

    private int rarityOrdinal(GameObjectDefinition<?> definition) {
        if (definition instanceof HasRarityDefinition) {
            return ((HasRarityDefinition) definition).getRarity().ordinal();
        }
        return Integer.MAX_VALUE;
    }

}