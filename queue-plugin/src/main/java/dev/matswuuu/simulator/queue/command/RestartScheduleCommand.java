package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.QueueTitleService;
import dev.matswuuu.simulator.queue.config.TitleProperties;
import dev.matswuuu.simulator.restart.RestartService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.FullStringArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.argument.TimeArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class RestartScheduleCommand extends BukkitCommand {

    /**
     * The commander has no way to skip an optional positional, so this literal is how a caller
     * leaves a slot empty - in particular to set a title without naming a status.
     */
    private static final String NULL_LITERAL = "null";

    private final TimeArgument durationArgument;
    private final StringArgument statusArgument;
    private final StringArgument titleArgument;
    private final FullStringArgument subtitleArgument;
    private final RestartService restartService;
    private final QueueTitleService titleService;

    public RestartScheduleCommand(RestartService restartService, QueueTitleService titleService) {
        super("schedule");
        setAliases(CommandUtils.getAllAliases("schedule"));
        this.restartService = restartService;
        this.titleService = titleService;
        this.durationArgument = TimeArgument.builder()
                .name("duration")
                .build();
        this.statusArgument = StringArgument.builder()
                .name("status")
                .required(false)
                .build();
        this.titleArgument = StringArgument.builder()
                .name("title")
                .required(false)
                .build();
        // Only the last positional can be greedy, and the subtitle is the field here that actually
        // needs spaces - the title and the status are both short enough to stay single tokens.
        this.subtitleArgument = FullStringArgument.builder()
                .name("subtitle")
                .required(false)
                .build();
        setArguments(durationArgument, statusArgument, titleArgument, subtitleArgument);
        setPermission("simulator.command.restart");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        long durationMillis = execution.getArgumentValue(durationArgument);
        String status = absentIfNullLiteral(execution.getArgumentValue(statusArgument));
        String title = absentIfNullLiteral(execution.getArgumentValue(titleArgument));
        String subtitle = absentIfNullLiteral(execution.getArgumentValue(subtitleArgument));

        restartService.schedule(durationMillis, status);
        // A title is independent of the status: given one, it is shown as typed; given only a
        // status, it picks the title out of the config. With neither the default title applies.
        titleService.setStatus(status, title == null ? null : new TitleProperties(title, subtitle));

        execution.getSender().sendMessage(
                "Restart scheduled in " + durationMillis + " ms. Reason: "
                        + restartService.getReason());
    }

    private static String absentIfNullLiteral(String value) {
        return value == null || value.isBlank() || NULL_LITERAL.equalsIgnoreCase(value) ? null : value;
    }

}