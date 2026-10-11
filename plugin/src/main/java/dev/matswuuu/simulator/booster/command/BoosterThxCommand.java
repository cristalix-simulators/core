package dev.matswuuu.simulator.booster.command;

import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class BoosterThxCommand extends BukkitCommand {

    private final BoosterService boosterService;

    public BoosterThxCommand(BoosterService boosterService) {
        super("thx");
        setAliases(CommandUtils.getAllAliases("thx"));
        this.boosterService = boosterService;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        boosterService.playerThx(simulatorPlayer);
    }

}
