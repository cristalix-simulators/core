package dev.matswuuu.simulator.battlepass.command;

import dev.matswuuu.simulator.battlepass.BattlePassMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class BattlePassCommand extends BukkitCommand {

    private final BattlePassMenu battlePassMenu;

    public BattlePassCommand(BattlePassMenu battlePassMenu) {
        super("battlepass");
        this.battlePassMenu = battlePassMenu;
        setAliases(CommandUtils.getAllAliases("battlepass", "bp"));
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        battlePassMenu.open(simulatorPlayer);
    }

}
