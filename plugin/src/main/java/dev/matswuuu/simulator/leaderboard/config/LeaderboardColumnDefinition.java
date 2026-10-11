package dev.matswuuu.simulator.leaderboard.config;

import dev.matswuuu.simulator.leaderboard.LeaderboardFormat;
import lombok.Data;
import ru.cristalix.core.statistic.StatisticPeriod;

/**
 * One column of a leaderboard, as declared in {@code simulator.leaderboard}.
 *
 * <p>A column is index-aligned with the {@link gg.cristalix.wada.component.board.data.Board} it is
 * rendered on: {@code columns.get(0)} fills the board's first cell of every row. That alignment is
 * checked against {@code board.getColumns()} when the leaderboard is built, because Wada serialises
 * board rows flat and row-major with no per-row column count — a row whose cell count disagrees with
 * the board's column count is not rejected server-side, it just shifts every later cell on the client.
 *
 * <p>{@link #criterion} and {@link #period} are only meaningful for columns served by a provider that
 * reads statistics, {@link #path} and {@link #bigNumber} only for one that reads the player
 * document, {@link #resource} only for one that reads a resource out of the player's inventory, and
 * {@link #rank} only for the one column that orders the board. Whether they are required therefore
 * depends on {@link #provider}, which no bean-validation annotation here can see, so the checks live
 * on the provider instead:
 * {@link dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider#validate} does nothing by
 * default and each provider that needs configuration of its own rejects what it cannot honour.
 */
@Data
public class LeaderboardColumnDefinition {

    /**
     * Key of the {@link dev.matswuuu.simulator.leaderboard.provider.LeaderboardDataProvider} that fills
     * this column, and required: a key nothing has registered for is rejected when the leaderboard is
     * built. {@code player} is the built-in player display name column.
     */
    private String provider;
    /**
     * Statistic this column reads, for statistic-backed columns. Required, and shared with the
     * ranking column's period, when {@link #provider} is a statistics provider.
     */
    private String criterion;
    /**
     * Statistic period this column reads, for statistic-backed columns. Must equal the ranking
     * column's period: one statistics fetch returns the whole period map, so a column on a different
     * period would silently read a value that was never fetched.
     */
    private StatisticPeriod period;
    /**
     * Dotted field path inside the player document this column reads, for player-document-backed
     * columns. Required when {@link #provider} is
     * {@link dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider}.
     *
     * <p>Deliberately not a reuse of {@link #criterion}: a criterion is the last segment of a Core
     * API statistic key ({@code _statistic.<subServer>.<PERIOD>.<uniqueId>.<criterion>}), whereas this
     * is a path through a Mongo document, and the two would be indistinguishable on a column that
     * somehow named both.
     */
    private String path;
    /**
     * Name of the resource this column reads, for columns served by
     * {@link dev.matswuuu.simulator.leaderboard.provider.PlayerResourceLeaderboardDataProvider}.
     * Required when {@link #provider} is that provider.
     *
     * <p>A <em>name</em> and not a path, which is the whole point of that provider: every resource a
     * player holds is an element of one shared array, at whatever index that player first obtained it
     * at, so there is no fixed path that means "this player's money" — {@code inventory.items.other.0.value}
     * is a different resource for a different player. The alternative to naming the resource would be
     * addressing it by index, which ranks a board of different resources.
     */
    private String resource;
    /**
     * Declares that the value at {@link #path} is a {@code BigNumberDocument} — the
     * {@code {mantissa, exponent}} object {@code SimulatorPlayerDocument#statistics} and
     * {@code GameResourceDocument#value} both serialise to — rather than a plain number. Read by
     * {@link dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider} for both
     * ranking and rendering.
     *
     * <p>Explicit rather than sniffed, because the provider only has the path when it builds the
     * query and cannot tell a {@code {mantissa, exponent}} object from a plain number by looking at
     * it: the two shapes are read differently, and a BigNumber cannot be ordered by a Mongo sort at
     * all, so a provider that guessed would produce a board with real-looking numbers on it in the
     * wrong order, with nothing thrown and nothing logged. Declaring it costs one config line and
     * makes a wrong guess impossible.
     */
    private boolean bigNumber;
    /** How this column's numeric value is rendered. */
    private LeaderboardFormat format = LeaderboardFormat.RAW_NUMBER;
    /**
     * Marks the one column whose criterion and period order the board. Exactly one column per
     * leaderboard must set this; its provider's entry order is the rank order.
     */
    private boolean rank;

}
