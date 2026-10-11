package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.QueueTitleService;
import dev.matswuuu.simulator.restart.RestartService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;

public class RestartCommand extends BukkitCommand {

    public RestartCommand(RestartService restartService, QueueTitleService titleService) {
        super("restart");
        setAliases(CommandUtils.getAllAliases("restart"));
        setPermission("simulator.command.restart");
        addSubCommand(new RestartScheduleCommand(restartService, titleService));
        addSubCommand(new RestartCancelCommand(restartService, titleService));
    }

}