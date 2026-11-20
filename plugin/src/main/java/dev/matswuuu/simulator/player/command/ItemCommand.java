package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;

/**
 * Admin entry point for arbitrary inventory edits.
 *
 * <ul>
 *     <li>{@code /item give <item> [amount] [target]}</li>
 *     <li>{@code /item take <item> [amount|all] [target]}</li>
 *     <li>{@code /item clear <filter> [target]}</li>
 * </ul>
 */
public class ItemCommand extends BukkitCommand {

    public ItemCommand(GameObjectService gameObjectService,
                       SimulatorPlayerService<?> playerService,
                       AuraService auraService,
                       PetService petService) {
        super("item");
        setAliases(CommandUtils.getAllAliases("item"));
        addSubCommand(new ItemGiveCommand(gameObjectService, playerService, auraService, petService));
        addSubCommand(new ItemTakeCommand(gameObjectService, playerService, auraService, petService));
        addSubCommand(new ItemClearCommand(gameObjectService, playerService, auraService, petService));
    }

}
