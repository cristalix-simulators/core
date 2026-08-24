package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.queue.QueueService;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class BlockRealmCommand extends BukkitCommand {

    private final IntegerArgument realmIdArgument;
    private final QueueService queueService;

    public BlockRealmCommand(QueueService queueService) {
        super("block-realm");
        this.queueService = queueService;
        this.realmIdArgument = IntegerArgument.builder()
                .name("realmId")
                .min(0)
                .build();
        setArguments(realmIdArgument);
        setPermission("simulator.command.realm.block");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        int realmId = execution.getArgumentValue(realmIdArgument);
        boolean blocked = queueService.toggleBlockedRealm(realmId);
        execution.getSender().sendMessage(
                (blocked ? "Blocked realm " : "Unblocked realm ") + realmId);
    }

}
