package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.restart.RestartService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.FullStringArgument;
import ru.cristalix.core.commander.argument.TimeArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class RestartScheduleCommand extends BukkitCommand {

    private final TimeArgument durationArgument;
    private final FullStringArgument reasonArgument;
    private final RestartService restartService;

    public RestartScheduleCommand(RestartService restartService) {
        super("schedule");
        setAliases(CommandUtils.getAllAliases("schedule"));
        this.restartService = restartService;
        this.durationArgument = TimeArgument.builder()
                .name("duration")
                .build();
        this.reasonArgument = FullStringArgument.builder()
                .name("reason")
                .required(false)
                .build();
        setArguments(durationArgument, reasonArgument);
        setPermission("simulator.command.restart");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        long durationMillis = execution.getArgumentValue(durationArgument);
        String reason = execution.getArgumentValue(reasonArgument);
        restartService.schedule(durationMillis, reason);
        execution.getSender().sendMessage(
                "Restart scheduled in " + durationMillis + " ms. Reason: "
                        + restartService.getReason());
    }

}
