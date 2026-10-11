package dev.matswuuu.simulator.world.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.TeleportWorldMenu;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class OpenWorldTeleportMenuCommand extends BukkitCommand {

    private final TeleportWorldMenu teleportWorldMenu;

    public OpenWorldTeleportMenuCommand(TeleportWorldMenu teleportWorldMenu) {
        super("worlds");
        setAliases(CommandUtils.getAllAliases("worlds"));
        this.teleportWorldMenu = teleportWorldMenu;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        teleportWorldMenu.open(simulatorPlayer);
    }

}
