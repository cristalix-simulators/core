package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.restart.RestartService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class RestartCancelCommand extends BukkitCommand {

    private final RestartService restartService;

    public RestartCancelCommand(RestartService restartService) {
        super("cancel");
        setAliases(CommandUtils.getAllAliases("cancel"));
        this.restartService = restartService;
        setPermission("simulator.command.restart");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        if (!restartService.isScheduled()) {
            execution.getSender().sendMessage("No restart is scheduled");
            return;
        }
        restartService.cancel();
        execution.getSender().sendMessage("Scheduled restart cancelled");
    }

}
