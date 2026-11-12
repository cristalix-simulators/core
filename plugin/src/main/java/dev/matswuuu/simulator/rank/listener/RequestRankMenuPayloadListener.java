package dev.matswuuu.simulator.rank.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rank.RankMenu;
import dev.matswuuu.simulator.rank.RankMenuPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

/**
 * Answers the client that picked another condition in the list of the rank menu.
 */
public class RequestRankMenuPayloadListener implements PayloadListener<RankMenuPayload> {

    private final RankMenu rankMenu;

    public RequestRankMenuPayloadListener(RankMenu rankMenu) {
        this.rankMenu = rankMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return RankMenuPayload.REQUEST_RANK_MENU;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RankMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        rankMenu.load(simulatorPlayer, payload.getOffset(), payload.getRequestId());
    }

}
