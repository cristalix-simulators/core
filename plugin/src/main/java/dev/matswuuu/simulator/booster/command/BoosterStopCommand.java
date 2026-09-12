package dev.matswuuu.simulator.booster.command;

import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.util.CommandUtils;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class BoosterStopCommand extends BukkitCommand {

    private final StringArgument queueArgument = StringArgument.builder()
            .name("queue-id")
            .build();

    private final BoosterService boosterService;

    public BoosterStopCommand(BoosterService boosterService) {
        super("stop");
        setAliases(CommandUtils.getAllAliases("stop"));
        this.boosterService = boosterService;
        setPermission("simulator.booster.stop");
        setArguments(queueArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String queueId = execution.getArgumentValue(queueArgument);
        boosterService.stopBooster(queueId)
                .thenAccept(response -> execution.getSender().sendMessage("Booster " + queueId + ": " + response));
    }

}
