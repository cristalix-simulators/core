package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

import java.util.UUID;

public class OpenInventoryCommand extends BukkitCommand {

    public static final String MOD_VIEW = "simulator.inventory.mod_view";
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder()
            .name("target")
            .required(false)
            .build();
    private final InventoryMenu inventoryMenu;

    public OpenInventoryCommand(InventoryMenu inventoryMenu) {
        super("inventory");
        setAliases(CommandUtils.getAllAliases("inventory"));
        this.inventoryMenu = inventoryMenu;
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(targetArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        UUID viewerId = simulatorPlayer.getId();
        UUID targetId = execution.getArgumentValue(targetArgument);

        if (targetId != null && !viewerId.equals(targetId) && !player.hasPermission(MOD_VIEW)) {
            return;
        }

        inventoryMenu.open(simulatorPlayer, targetId);
    }

}
