package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.BooleanArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class BlockQueueCommand extends BukkitCommand {

    private final BooleanArgument blockedArgument;
    private final QueueService queueService;

    public BlockQueueCommand(QueueService queueService) {
        super("block-queue");
        setAliases(CommandUtils.getAllAliases("block-queue"));
        this.queueService = queueService;
        this.blockedArgument = BooleanArgument.builder()
                .name("blocked")
                .build();
        setArguments(blockedArgument);
        setPermission("simulator.command.queue.block");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        boolean blocked = execution.getArgumentValue(blockedArgument);
        queueService.setQueueBlocked(blocked);
    }

}
