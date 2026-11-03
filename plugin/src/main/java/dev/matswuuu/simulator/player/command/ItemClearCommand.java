package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /item clear <filter> [target]} - wipes a whole inventory or one of its groups.
 *
 * <p>The filter is {@code all}, a page section ({@code aura}, {@code pet}, {@code other}) or a
 * registered item type ({@code resource}, {@code stat-booster}, ...). Resources are never left
 * missing: a wipe re-creates them at zero value.</p>
 */
public class ItemClearCommand extends AdminItemCommand {

    private static final String ALL = "all";
    private static final List<String> FILTERS = buildFilters();

    private final StringArgument filterArgument = StringArgument.builder()
            .name("filter")
            .options(FILTERS)
            .build();

    public ItemClearCommand(GameObjectService gameObjectService,
                            SimulatorPlayerService<?> playerService,
                            AuraService auraService,
                            PetService petService) {
        super("clear", "simulator.item.clear", gameObjectService, playerService, auraService, petService);
        setArguments(filterArgument, targetArgument);
    }

    private static List<String> buildFilters() {
        List<String> filters = new ArrayList<>();
        filters.add(ALL);
        filters.add(SimulatorPlayerInventory.OTHER);
        filters.add(Aura.TYPE);
        filters.add(Pet.TYPE);
        filters.addAll(GameObject.REGISTRY.getRegistry().keySet());
        return filters.stream()
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    protected void handleItem(BukkitCommandExecution execution) {
        String filter = execution.getArgumentValue(filterArgument);
        if (!ALL.equalsIgnoreCase(filter)
                && FILTERS.stream().noneMatch(known -> known.equalsIgnoreCase(filter))) {
            sendErrorMessage(execution, "Unknown filter: %s. Expected one of: %s".formatted(
                    filter, String.join(", ", FILTERS)));
            return;
        }

        SimulatorPlayer target = resolveTarget(execution);
        if (target == null) {
            return;
        }

        SimulatorPlayerInventory inventory = target.getInventory();
        List<GameObject> matches = inventory.getItems().values().stream()
                .filter(item -> matches(inventory, item, filter))
                .toList();

        removeItems(target, matches);
        restoreResources(target);

        execution.getSender().sendMessage("Cleared %s item(s) from %s (%s)".formatted(
                matches.size(), target.getPlayer().getName(), filter));
    }

    private boolean matches(SimulatorPlayerInventory inventory, GameObject item, String filter) {
        if (ALL.equalsIgnoreCase(filter)) {
            return true;
        }

        String itemType = inventory.getType(item);
        if (itemType == null) {
            return false;
        }
        if (filter.equalsIgnoreCase(itemType)) {
            return true;
        }
        return filter.equalsIgnoreCase(inventory.getSection(itemType));
    }

}
