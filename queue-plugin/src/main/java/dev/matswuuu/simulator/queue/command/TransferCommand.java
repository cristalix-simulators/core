package dev.matswuuu.simulator.queue.command;

import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.transfer.ITransferService;

public class TransferCommand extends BukkitCommand {

    private final StringArgument typeArgument;
    private final IntegerArgument idArgument;

    public TransferCommand() {
        super("transfer");
        setAliases(CommandUtils.getAllAliases("transfer"));
        this.typeArgument = StringArgument.builder()
                .name("type")
                .build();
        this.idArgument = IntegerArgument.builder()
                .name("id")
                .build();
        setArguments(typeArgument, idArgument);
        setAllowedExecutors(CommandExecutorType.CONSOLE);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String type = execution.getArgumentValue(typeArgument);
        int id = execution.getArgumentValue(idArgument);

        RealmId target = IRealmService.get().getCurrentRealmInfo().getRealmId();
        ITransferService.get().transferBatch(RealmId.of(type, id), target);
    }

}
