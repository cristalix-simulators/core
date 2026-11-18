package dev.matswuuu.simulator.rebirth.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.UUID;

@Slf4j
public class SetRebirthCommand extends BukkitCommand {

    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder()
            .name("target")
            .build();
    private final IntegerArgument rebirthArgument = new IntegerArgument(    "rebirth");

    public SetRebirthCommand() {
        super("set");
        setAliases(CommandUtils.getAllAliases("set"));
        setPermission("simulator.rebirth.set");
        setArguments(targetArgument, rebirthArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        UUID target = execution.getArgumentValue(targetArgument);
        int rebirth = execution.getArgumentValue(rebirthArgument);

        if (rebirth < 0) {
            execution.getSender().sendMessage("Rebirth must be >= 0");
            return;
        }

        Player targetPlayer = Bukkit.getPlayer(target);
        if (targetPlayer == null) {
            execution.getSender().sendMessage("Player is offline");
            return;
        }

        SimulatorPlayer simulatorPlayer = targetPlayer.getBungeePlayer();
        simulatorPlayer.setRebirth(rebirth);
        simulatorPlayer.invalidateStatCache();

        log.info("Set rebirth. targetId={}, rebirth={}", target, rebirth);
        execution.getSender().sendMessage(
                "Set rebirth %s to %s".formatted(rebirth, targetPlayer.getName()));
    }

}
