package dev.matswuuu.simulator.donate.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.Map;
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
        setPermission("simulator.fake");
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
        Map<String, Integer> fakeBalance = simulatorPlayer.getFakeBalance();
        fakeBalance.put(currency, amount);

        ComponentBuilder builder = new ComponentBuilder(new TextComponent("§7current fake balance:"));
        fakeBalance.forEach((key, value) ->
                builder.append(new TextComponent("\n"))
                        .append(new TextComponent("§7%s - §a%s".formatted(key, value)))
        );
        execution.getSender().sendMessage(builder.create());
    }

}
