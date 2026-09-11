package dev.matswuuu.simulator.donate.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.UUID;

public class GiveFakeBalanceCommand extends BukkitCommand {

    private final StringArgument currencyArgument = new StringArgument("currency");
    private final IntegerArgument amountArgument = new IntegerArgument("amount");
    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder()
            .name("target")
            .required(false)
            .build();

    public GiveFakeBalanceCommand() {
        super("fake");
        setAliases(CommandUtils.getAllAliases("fake"));
        setPermission("simulator.donate.fake-balance");
        setArguments(currencyArgument, amountArgument, targetArgument);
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

        String currency = execution.getArgumentValue(currencyArgument);
        int amount = execution.getArgumentValue(amountArgument);

        SimulatorPlayer simulatorPlayer = targetPlayer.getBungeePlayer();
        simulatorPlayer.getFakeBalance().put(currency, amount);
    }

}
