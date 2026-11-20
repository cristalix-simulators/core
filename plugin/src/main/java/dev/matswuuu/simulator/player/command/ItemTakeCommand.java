package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.List;

/**
 * {@code /item take <item> [amount|all] [target]} - removes items by name.
 *
 * <p>Without an amount every matching item is taken. Countable stacks lose the given quantity
 * (resources are floored at zero instead of being dropped), unique objects lose that many copies.
 * Aura and pet locks do not protect their owner from this command.</p>
 */
public class ItemTakeCommand extends AdminItemCommand {

    private static final String ALL = "all";

    private final StringArgument itemArgument = StringArgument.builder()
            .name("item")
            .tabCompleter((_, input) -> completeDefinitionNames(input))
            .build();
    private final StringArgument amountArgument = StringArgument.builder()
            .name("amount")
            .required(false)
            .options(List.of(ALL))
            .build();

    public ItemTakeCommand(GameObjectService gameObjectService,
                           SimulatorPlayerService<?> playerService,
                           AuraService auraService,
                           PetService petService) {
        super("take", "simulator.item.take", gameObjectService, playerService, auraService, petService);
        setArguments(itemArgument, amountArgument, targetArgument);
    }

    @Override
    protected void handleItem(BukkitCommandExecution execution) {
        String itemName = execution.getArgumentValue(itemArgument);
        String rawAmount = execution.getArgumentValue(amountArgument);
        boolean takeAll = rawAmount == null || ALL.equalsIgnoreCase(rawAmount);
        BigNumber amount = takeAll ? null : parseAmount(execution, rawAmount);
        if (!takeAll && amount == null) {
            return;
        }
        if (amount != null && amount.lessThan(1)) {
            sendErrorMessage(execution, "Amount must be at least 1.");
            return;
        }

        SimulatorPlayer target = resolveTarget(execution);
        if (target == null) {
            return;
        }

        List<GameObject> matches = target.getInventory().getItems().values().stream()
                .filter(item -> item.getName().equals(itemName))
                .toList();
        if (matches.isEmpty()) {
            sendErrorMessage(execution, "No %s in %s's inventory.".formatted(
                    itemName, target.getPlayer().getName()));
            return;
        }

        BigNumber removed = remove(target, matches, amount);
        execution.getSender().sendMessage("Took %s x%s from %s".formatted(
                itemName, BigNumber.format(removed), target.getPlayer().getName()));
    }

    private BigNumber remove(SimulatorPlayer target, List<GameObject> matches, BigNumber amount) {
        GameObject first = matches.getFirst();
        if (!(first instanceof CountableItem countableItem)) {
            int count = amount == null ? matches.size() : Math.min(amount.toInt(), matches.size());
            removeItems(target, matches.subList(0, count));
            return new BigNumber(count);
        }

        BigNumber current = countableItem.getQuantity();
        if (amount != null && amount.lessThan(current)) {
            countableItem.setQuantity(current.subtract(amount));
            return amount;
        }

        if (first instanceof GameResource) {
            countableItem.setQuantity(BigNumber.ZERO);
        } else {
            removeItems(target, List.of(first));
        }
        return current;
    }

}
