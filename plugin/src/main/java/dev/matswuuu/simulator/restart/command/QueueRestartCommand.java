package dev.matswuuu.simulator.restart.command;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.restart.ScheduleRestartPayload;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.FullStringArgument;
import ru.cristalix.core.commander.argument.TimeArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.network.ISocketClient;

public class QueueRestartCommand extends BukkitCommand {

    private final TimeArgument durationArgument;
    private final FullStringArgument reasonArgument;
    private final ISocketClient socketClient;

    public QueueRestartCommand(ISocketClient socketClient) {
        super("schedule");
        setAliases(CommandUtils.getAllAliases("schedule"));
        this.socketClient = socketClient;
        this.durationArgument = TimeArgument.builder()
                .name("duration")
                .build();
        this.reasonArgument = FullStringArgument.builder()
                .name("reason")
                .required(false)
                .build();
        setArguments(durationArgument, reasonArgument);
        setPermission("simulator.queue-restart");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        long durationMillis = execution.getArgumentValue(durationArgument);
        String reason = execution.getArgumentValue(reasonArgument);
        ScheduleRestartPayload payload = new ScheduleRestartPayload(durationMillis, reason);
        socketClient.write(SimulatorPlugin.NAMESPACE, payload);
        execution.getSender().sendMessage(
                "Queue restart scheduled in " + durationMillis + " ms. Reason: "
                        + (reason == null || reason.isBlank() ? "*" : reason));
    }

}
