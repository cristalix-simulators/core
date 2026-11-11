package dev.matswuuu.simulator.rank.command;

import dev.matswuuu.simulator.rank.RankMenu;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

/**
 * Opens the rank menu.
 */
public class RankCommand extends BukkitCommand {

    private final RankMenu rankMenu;

    public RankCommand(RankMenu rankMenu) {
        super("rank");
        setAliases(CommandUtils.getAllAliases("rank"));
        this.rankMenu = rankMenu;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        rankMenu.open(player.getBungeePlayer());
    }

}
