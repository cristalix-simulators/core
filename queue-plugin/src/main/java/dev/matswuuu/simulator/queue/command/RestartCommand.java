package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.restart.RestartService;
import ru.cristalix.core.commander.BukkitCommand;

public class RestartCommand extends BukkitCommand {

    public RestartCommand(RestartService restartService) {
        super("restart");
        setPermission("simulator.command.restart");
        addSubCommand(new RestartScheduleCommand(restartService));
        addSubCommand(new RestartCancelCommand(restartService));
    }

}
