package dev.matswuuu.simulator.restart.command;

import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.network.ISocketClient;

public class RestartCommand extends BukkitCommand {

    public RestartCommand(ISocketClient socketClient) {
        super("restart");
        setAliases(CommandUtils.getAllAliases("restart"));
        addSubCommand(new QueueRestartCommand(socketClient));
    }

}
