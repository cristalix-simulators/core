package dev.matswuuu.simulator.leaderboard.command;

import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import ru.cristalix.core.commander.BukkitCommand;

public class LeaderboardCommand extends BukkitCommand {

    public LeaderboardCommand(LeaderboardService leaderboardService) {
        super("board");
        addSubCommand(new UpdateLeaderboardCommand(leaderboardService));
    }

}
