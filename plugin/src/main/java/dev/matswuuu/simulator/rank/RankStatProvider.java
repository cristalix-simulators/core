package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rank.config.RankCondition;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;

/**
 * Stat bonuses of the ranks a player reached.
 *
 * <p>Only the current rank of every condition counts: the ranks below it are not added on top,
 * so a player at rank three gets the bonus of rank three alone. The ranks are worked out from
 * the counters on every call, so the bonus follows progress and config reloads without
 * re-registering the provider; {@link RankService#addProgress} invalidates the stat cache when
 * the current rank changes.
 */
public class RankStatProvider implements StatProvider {

    private final RankService rankService;
    private final SimulatorPlayer simulatorPlayer;

    public RankStatProvider(RankService rankService, SimulatorPlayer simulatorPlayer) {
        this.rankService = rankService;
        this.simulatorPlayer = simulatorPlayer;
    }

    @Override
    public Collection<Stat> getStats() {
        return rankService.getConditions().stream()
                .map(condition -> rankService.getBonusStat(simulatorPlayer, condition))
                .filter(Objects::nonNull)
                .toList();
    }

}
