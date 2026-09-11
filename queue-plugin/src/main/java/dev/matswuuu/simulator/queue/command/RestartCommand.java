package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.restart.RestartService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;

public class RestartCommand extends BukkitCommand {

    public RestartCommand(RestartService restartService) {
        super("restart");
        setAliases(CommandUtils.getAllAliases("restart"));
        setPermission("simulator.command.restart");
        addSubCommand(new RestartScheduleCommand(restartService));
        addSubCommand(new RestartCancelCommand(restartService));
    }

}
