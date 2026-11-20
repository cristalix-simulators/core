package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.util.CommandUtils;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Common wiring of the {@code /item} admin subcommands.
 *
 * <p>These commands mutate another player's inventory outside of the gameplay flows, so they
 * deliberately bypass aura/pet locks while still keeping the player state
 * consistent: active auras and pets are unselected through their services, and resources are
 * re-created at zero after a wipe so {@code requireResource} keeps working.</p>
 */
@Slf4j
@SuppressWarnings("rawtypes")
public abstract class AdminItemCommand extends BukkitCommand {

    protected final GameObjectService gameObjectService;
    protected final SimulatorPlayerService playerService;
    protected final AuraService auraService;
    protected final PetService petService;

    protected final AsyncUserArgument targetArgument = AsyncUserArgument.builder()
            .name("target")
            .required(false)
            .build();

    protected AdminItemCommand(String name,
                               String permission,
                               GameObjectService gameObjectService,
                               SimulatorPlayerService<?> playerService,
                               AuraService auraService,
                               PetService petService) {
        super(name);
        setAliases(CommandUtils.getAllAliases(name));
        setPermission(permission);
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.auraService = auraService;
        this.petService = petService;
    }

    /**
     * Runs the subcommand on the main thread: the {@code target} argument resolves
     * asynchronously, so the handler cannot assume it is already there.
     */
    @Override
    protected final void onHandle(BukkitCommandExecution execution) {
        scheduleHandler(() -> {
            try {
                handleItem(execution);
            } catch (RuntimeException e) {
                log.error("Failed to run an item command. sender={}",
                        execution.getSender().getDelegate().getName(), e);
                sendErrorMessage(execution, "Item command failed: " + e.getMessage());
            }
        });
    }

    /**
     * @param execution the execution to act on, already on the main thread
     */
    protected abstract void handleItem(BukkitCommandExecution execution);

    /**
     * Resolves the {@code target} argument, defaulting to the sender's own inventory.
     *
     * @return the loaded player, or {@code null} after an error message was sent
     */
    protected SimulatorPlayer resolveTarget(BukkitCommandExecution execution) {
        UUID targetId = execution.getArgumentValue(targetArgument);
        if (targetId == null) {
            if (!execution.getSender().isPlayer()) {
                sendErrorMessage(execution, "Specify a target: the console has no inventory.");
                return null;
            }
            targetId = execution.getSender().getPlayer().getUniqueId();
        }

        Player player = Bukkit.getPlayer(targetId);
        SimulatorPlayer simulatorPlayer = player == null ? null : player.getBungeePlayer();
        if (simulatorPlayer == null) {
            sendErrorMessage(execution, "Target player is not online: " + targetId);
        }
        return simulatorPlayer;
    }

    /**
     * Parses a possibly suffixed amount ({@code 100}, {@code 10K}, ...).
     *
     * @return the parsed amount, or {@code null} after an error message was sent
     */
    protected BigNumber parseAmount(BukkitCommandExecution execution, String input) {
        try {
            return BigNumber.parseSuffixed(input);
        } catch (NumberFormatException e) {
            sendErrorMessage(execution, "Invalid amount: " + input);
            return null;
        }
    }

    protected List<String> completeDefinitionNames(String input) {
        return gameObjectService.getDefinitionNames().stream()
                .filter(name -> name.startsWith(input))
                .sorted()
                .toList();
    }

    /**
     * Removes the given items without the gameplay locks: auras and pets go through their
     * services so the active selection and the client visuals are dropped too.
     */
    protected void removeItems(SimulatorPlayer simulatorPlayer, Collection<GameObject> items) {
        List<UUID> auraIds = new ArrayList<>();
        List<UUID> petIds = new ArrayList<>();
        for (GameObject item : items) {
            if (item instanceof Aura aura) {
                aura.setLocked(false);
                auraIds.add(aura.getId());
            } else if (item instanceof Pet pet) {
                pet.setLocked(false);
                petIds.add(pet.getId());
            } else {
                playerService.takeItem(simulatorPlayer, item);
            }
        }

        if (!auraIds.isEmpty()) {
            auraService.deleteAuras(simulatorPlayer, auraIds);
        }
        if (!petIds.isEmpty()) {
            petService.deletePets(simulatorPlayer, petIds);
        }
    }

    /**
     * Re-creates every configured resource the inventory lost at zero value, so the economy
     * lookups keep resolving after a wipe.
     */
    protected void restoreResources(SimulatorPlayer simulatorPlayer) {
        for (GameResourceDefinition definition : gameObjectService.getAllDefinitions(GameResourceDefinition.class)) {
            if (simulatorPlayer.getResource(definition.getName()).isPresent()) {
                continue;
            }

            GameResource resource = gameObjectService.create(definition);
            resource.setValue(BigNumber.ZERO);
            simulatorPlayer.addResource(resource);
        }
    }

}
