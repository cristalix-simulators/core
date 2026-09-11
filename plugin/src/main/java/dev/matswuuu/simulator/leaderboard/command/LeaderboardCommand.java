package dev.matswuuu.simulator.leaderboard.command;

import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;

public class LeaderboardCommand extends BukkitCommand {

    public LeaderboardCommand(LeaderboardService leaderboardService) {
        super("board");
        setAliases(CommandUtils.getAllAliases("board"));
        addSubCommand(new UpdateLeaderboardCommand(leaderboardService));
    }

}
