package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * {@code /item give <item|all> [amount] [target]} - grants any configured game object within the
 * inventory limits. The amount becomes the stack size of countable items; unique objects
 * (auras, pets, ...) are given one at a time. {@code all} gives every configured game object.
 */
public class ItemGiveCommand extends AdminItemCommand {

    private static final String ALL = "all";

    private final StringArgument itemArgument = StringArgument.builder()
            .name("item")
            .tabCompleter((_, input) -> Stream.concat(
                    ALL.startsWith(input) ? Stream.of(ALL) : Stream.empty(),
                    completeDefinitionNames(input).stream()).toList())
            .build();
    private final StringArgument amountArgument = StringArgument.builder()
            .name("amount")
            .required(false)
            .build();

    public ItemGiveCommand(GameObjectService gameObjectService,
                           SimulatorPlayerService<?> playerService,
                           AuraService auraService,
                           PetService petService) {
        super("give", "simulator.item.give", gameObjectService, playerService, auraService, petService);
        setArguments(itemArgument, amountArgument, targetArgument);
    }

    @Override
    protected void handleItem(BukkitCommandExecution execution) {
        String itemName = execution.getArgumentValue(itemArgument);
        boolean giveAll = ALL.equalsIgnoreCase(itemName);
        if (!giveAll && !gameObjectService.hasDefinition(itemName)) {
            sendErrorMessage(execution, "Unknown item: " + itemName);
            return;
        }

        SimulatorPlayer target = resolveTarget(execution);
        if (target == null) {
            return;
        }

        String rawAmount = execution.getArgumentValue(amountArgument);
        BigNumber amount = rawAmount == null ? new BigNumber(1) : parseAmount(execution, rawAmount);
        if (amount == null) {
            return;
        }
        if (amount.lessThan(1)) {
            sendErrorMessage(execution, "Amount must be at least 1.");
            return;
        }

        if (giveAll) {
            giveAll(execution, target, amount);
            return;
        }

        GameObject item = gameObjectService.create(itemName, target);
        if (item instanceof CountableItem countableItem) {
            countableItem.setQuantity(amount);
        } else if (amount.greaterThan(1)) {
            sendErrorMessage(execution,
                    "Cannot give more than one %s: it is a unique item.".formatted(itemName));
            return;
        }

        if (!playerService.addItem(target, item)) {
            sendErrorMessage(execution, "%s's inventory limit for %s is reached.".formatted(
                    target.getPlayer().getName(), itemName));
            return;
        }
        execution.getSender().sendMessage("Gave %s x%s to %s".formatted(
                itemName, BigNumber.format(amount), target.getPlayer().getName()));
    }

    /**
     * Gives one of every configured game object: countable items get the whole amount as their
     * stack size, unique objects are given once. Items over the inventory limit are skipped.
     */
    @SuppressWarnings("unchecked")
    private void giveAll(BukkitCommandExecution execution, SimulatorPlayer target, BigNumber amount) {
        List<String> skipped = new ArrayList<>();
        int given = 0;
        for (String name : gameObjectService.getDefinitionNames().stream().sorted().toList()) {
            GameObject item = gameObjectService.create(name, target);
            if (item instanceof Perk) continue;

            if (item instanceof CountableItem countableItem) {
                countableItem.setQuantity(amount);
            }

            if (playerService.addItem(target, item)) {
                given++;
            } else {
                skipped.add(name);
            }
        }

        execution.getSender().sendMessage("Gave %d items (x%s each countable) to %s".formatted(
                given, BigNumber.format(amount), target.getPlayer().getName()));
        if (!skipped.isEmpty()) {
            sendErrorMessage(execution, "Inventory limit reached for: " + String.join(", ", skipped));
        }
    }

}
