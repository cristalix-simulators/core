package dev.matswuuu.simulator.game.resource.command;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.UUID;

public class AddResourceCommand extends BukkitCommand {

    private final StringArgument resourceArgument = new StringArgument("resource");
    private final StringArgument amountArgument = new StringArgument("amount");
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder()
            .name("target")
            .required(false)
            .build();

    public AddResourceCommand() {
        super("add-resource");
        setAliases(CommandUtils.getAllAliases("add-resource"));
        setPermission("simulator.add-resource");
        setArguments(resourceArgument, amountArgument, targetArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        UUID target = execution.getArgumentValue(targetArgument);
        Player targetPlayer = Bukkit.getPlayer(target);
        if (targetPlayer == null && target == null) {
            targetPlayer = execution.getSender().getPlayer();
        } else if (targetPlayer == null) {
            execution.getSender().sendMessage("Player is offline");
            return;
        }

        String resourceName = execution.getArgumentValue(resourceArgument);

        String amountInput = execution.getArgumentValue(amountArgument);
        double amount = BigNumber.parseSuffixed(amountInput).toDouble();

        SimulatorPlayer simulatorPlayer = targetPlayer.getBungeePlayer();
        simulatorPlayer.addResource(resourceName, amount);

        execution.getSender().sendMessage(
                "Added %s %s to %s".formatted(resourceName, amount, targetPlayer.getName()));
    }

}
