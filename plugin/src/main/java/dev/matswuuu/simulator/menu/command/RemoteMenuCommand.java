package dev.matswuuu.simulator.menu.command;

import dev.matswuuu.simulator.menu.RemoteMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class RemoteMenuCommand extends BukkitCommand {

    private final RemoteMenu remoteMenu;

    public RemoteMenuCommand(RemoteMenu remoteMenu) {
        super("remote");
        this.remoteMenu = remoteMenu;
        setAliases(CommandUtils.getAllAliases("remote"));
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        remoteMenu.open(simulatorPlayer);
    }

}
