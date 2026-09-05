package dev.matswuuu.simulator.glossary;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.entity.Player;

import java.util.*;

public class GlossaryMenu {

    private static final String PET_CATEGORY = "pet";
    private static final String AURA_CATEGORY = "aura";
    private static final int PAGE_SIZE = 50;

    private static final Map<String, String> CATEGORIES = createCategories();

    private static Map<String, String> createCategories() {
        Map<String, String> categories = new LinkedHashMap<>();
        categories.put(PET_CATEGORY, "Питомцы");
        categories.put(AURA_CATEGORY, "Ауры");
        return categories;
    }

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

    public void open(Player player) {
        GlossaryMenuPayload payload = new GlossaryMenuPayload();
        payload.setCategories(CATEGORIES);
        messageService.send(player, GlossaryMenuPayload.OPEN_GLOSSARY_MENU, payload);
    }

    public void loadItems(Player player, GlossaryMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String category = payload.getCategory();
        int offset = payload.getOffset();

        List<GameObjectDefinition<?>> definitions = getCategoryDefinitions(category);
        definitions.sort(Comparator.comparingInt(this::worldIndex).thenComparingInt(this::rarityOrdinal));

        List<ObjectData> batch = new ArrayList<>();
        for (GameObjectDefinition<?> definition : LazyLoadingUtils.getBatch(definitions, PAGE_SIZE, offset)) {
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
            batch.add(data);
        }

        GlossaryMenuPayload response = new GlossaryMenuPayload();
        response.setTotal(definitions.size());
        response.setObjects(batch);
        messageService.send(player, GlossaryMenuPayload.RESPONSE_GLOSSARY_MENU, response);
    }

    private List<GameObjectDefinition<?>> getCategoryDefinitions(String category) {
        List<GameObjectDefinition<?>> definitions = new ArrayList<>();
        switch (category) {
            case PET_CATEGORY:
                definitions.addAll(gameObjectService.getAllDefinitions(PetDefinition.class));
                break;
            case AURA_CATEGORY:
                definitions.addAll(gameObjectService.getAllDefinitions(AuraDefinition.class));
                break;
            default:
                throw new IllegalArgumentException("Unknown glossary category: " + category);
        }
        return definitions;
    }

    private boolean isAvailable(SimulatorPlayer player,
                                GameObjectDefinition<?> definition) {
        // TODO: Implement world check
        return true;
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