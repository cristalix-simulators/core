package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.QueueTitleService;
import dev.matswuuu.simulator.restart.RestartService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class RestartCancelCommand extends BukkitCommand {

    private final RestartService restartService;
    private final QueueTitleService titleService;

    public RestartCancelCommand(RestartService restartService, QueueTitleService titleService) {
        super("cancel");
        setAliases(CommandUtils.getAllAliases("cancel"));
        this.restartService = restartService;
        this.titleService = titleService;
        setPermission("simulator.command.restart");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        if (!restartService.isScheduled()) {
            execution.getSender().sendMessage("No restart is scheduled");
            return;
        }
        restartService.cancel();
        // The status that named the title is gone, so the queue falls back to the default title
        // rather than leaving players on a screen announcing a restart that is no longer scheduled.
        titleService.clear();
        execution.getSender().sendMessage("Scheduled restart cancelled");
    }

}