package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the one {@link BigNumber} comparison rule the leaderboard providers share.
 *
 * <p>Two providers rank in Java — {@link PlayerLeaderboardDataProvider} for a {@code bigNumber} column
 * and {@link PlayerResourceLeaderboardDataProvider} for a named resource — because the database cannot
 * express the order: a {@code BigNumber} is stored as {@code {mantissa, exponent}}, no single field holds
 * the value, and a compound sort key on the two halves is delivered in whichever order their
 * <em>names</em> hash to, which is wrong for half of all paths. So the ordering lives in
 * {@link PlayerDocumentValues}, and it is pinned here once rather than once per provider: two copies of
 * a comparison rule are two opportunities for the copy to be the one that is wrong, and nothing compares
 * them against each other.
 *
 * <p>Every failure this file guards against is silent. Order the board by mantissa and {@code 1E18}
 * lands behind {@code 9E17}; order it by {@code double} and everything past {@code 1.8e308} ties on
 * {@link Double#POSITIVE_INFINITY}, leaving the richest players on the board in whatever order they
 * arrived; hand-roll {@code (exponent, mantissa)} and {@link BigNumber#ZERO} — which carries no
 * comparable exponent because the constructor canonicalises it to {@code mantissa = 0, exponent = 0} —
 * sorts <em>above</em> every positive fraction. None of those throws, and all of them leave a board
 * rendering real numbers in an order nobody believes.
 *
 * <p>So the rule under test is not "descending" in the abstract but {@link BigNumber#compareTo}
 * reversed, and each of those three ways to disagree with it is asserted rather than assumed.
 */
class PlayerDocumentValuesRankingTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-0000000000c3");
    private static final UUID FOURTH = UUID.fromString("00000000-0000-0000-0000-0000000000d4");

    private static PlayerDocumentValues.RankedRow row(UUID playerId, double mantissa, long exponent) {
        return new PlayerDocumentValues.RankedRow(playerId, new BigNumber(mantissa, exponent),
                List.of(BigNumber.format(new BigNumber(mantissa, exponent))));
    }

    private static List<UUID> playerIdsOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::playerId).toList();
    }

    private static List<Long> ranksOf(List<LeaderboardEntry> entries) {
        return entries.stream().map(LeaderboardEntry::rank).toList();
    }

    /**
     * The exponent decides, so a value with the smaller mantissa can outrank one with the larger.
     *
     * <p>{@code 1E18} and {@code 9E17} are the pair this whole file is about, because {@link BigNumber}'s
     * constructor normalises the mantissa into {@code [1, 10)}: nine and one are both legal leading
     * digits, and every exponent gap outweighs every possible mantissa difference within one. Order the
     * board by mantissa — which is what a compound sort key does whenever the two halves reach the
     * database the other way round — and the quintillion lands behind the nine hundred quadrillion while
     * both numbers display perfectly.
     *
     * <p>Asserted on the comparator itself as well as through the ranking, because the comparator is
     * what both providers' rows go through and a helper that sorted correctly while exposing a comparator
     * that did not would be one refactor away from not.
     */
    @Test
    void ordersByExponentSoOneQuintillionOutranksNineHundredQuadrillion() {
        assertTrue(PlayerDocumentValues.BY_VALUE_DESCENDING.compare(new BigNumber(1, 18), new BigNumber(9, 17)) < 0,
                "the descending comparator must put 1E18 above 9E17, because 18 is the larger magnitude and the "
                        + "normalised mantissas 1.0 and 9.0 are both inside [1, 10) — a sign<0 here is the whole "
                        + "of what a BigNumber leaderboard ordering is");
        assertTrue(PlayerDocumentValues.BY_VALUE_DESCENDING.compare(new BigNumber(9, 17), new BigNumber(1, 18)) > 0,
                "the comparison has to be antisymmetric: a comparator that reported 'equal' in both directions "
                        + "would order the board by something else entirely and still sort without complaint");
        assertEquals(0, PlayerDocumentValues.BY_VALUE_DESCENDING.compare(new BigNumber(9, 17), new BigNumber(9, 17)),
                "two holders of exactly the same value tie, which is what lets the ranking keep them as two separate "
                        + "rows rather than collapsing the board");
    }

    /**
     * Values past {@code double} range are ordered, not tied.
     *
     * <p>{@code 1E400} and {@code 1E500} both convert to {@link Double#POSITIVE_INFINITY}, so any
     * implementation that compared the {@code double} the cells are rendered from would call them equal
     * and leave the two richest players on the board in whatever order the documents arrived in. The
     * magnitudes a {@code BigNumber} column exists to hold are exactly the ones past {@code 1.8e308},
     * which is what makes this the case to pin rather than a curiosity.
     *
     * <p>The first assertion is the premise, written down so a future {@link BigNumber} that stopped
     * overflowing there leaves this test protecting nothing rather than silently protecting nothing.
     */
    @Test
    void ordersMagnitudesPastDoubleRangeByTheirExponentRatherThanTheirInfinity() {
        assertEquals(Double.POSITIVE_INFINITY, new BigNumber(1, 400).toDouble(),
                "the premise of this test: past roughly 1.8e308 the double the board renders collapses, so the "
                        + "ordering cannot be decided by it");
        assertTrue(PlayerDocumentValues.BY_VALUE_DESCENDING.compare(new BigNumber(1, 500), new BigNumber(1, 400)) < 0,
                "1E500 is the larger value and must be ranked above 1E400, even though both are Infinity as doubles "
                        + "— ordering by the rendered double would leave the two richest players in an arbitrary order");
    }

    /**
     * Zero ranks below every positive fraction, which a hand-rolled exponent comparison gets backwards.
     *
     * <p>{@link BigNumber#ZERO} is stored as {@code mantissa = 0, exponent = 0}: the constructor
     * canonicalises zero to that pair rather than deriving a magnitude exponent for it, so a zero "has"
     * an exponent of 0 while a small positive number holds a negative one. A comparator spelled out here
     * as {@code (exponent desc, mantissa desc)} would therefore rank {@code 1E-5} <em>below</em> zero —
     * a player holding five millionths of a currency placed under a player holding none of it — while
     * {@link BigNumber#compareTo} ranks it correctly by sign.
     *
     * <p>Negative values are here for the same reason: {@code -5E3} is below {@code 5E3} because of its
     * sign, not because {@code -5} is the smaller mantissa, and a comparator that compared magnitudes
     * would put the negative number on top.
     */
    @Test
    void ranksZeroBelowEveryPositiveFractionAndNegativesBelowPositives() {
        assertTrue(PlayerDocumentValues.BY_VALUE_DESCENDING.compare(new BigNumber(1, -5), BigNumber.ZERO) < 0,
                "five millionths of a unit is more than nothing, even though its stored exponent is -5 against the "
                        + "zero sentinel's 0 — an exponent-first comparator written out here would invert this, which "
                        + "is why the rule is BigNumber's own comparison reversed rather than a second one");
        assertTrue(PlayerDocumentValues.BY_VALUE_DESCENDING.compare(BigNumber.ZERO, new BigNumber(1, -5)) > 0,
                "the comparison must be antisymmetric about the zero sentinel too, or a sort using it is undefined "
                        + "for that pair and may report a zero, which would silently merge the two rows");
        assertTrue(PlayerDocumentValues.BY_VALUE_DESCENDING.compare(new BigNumber(5, 3), new BigNumber(-5, 3)) < 0,
                "sign decides before magnitude: 5000 is above -5000, and comparing the mantissas would put -5 below "
                        + "5 and then invert the pair");
    }

    /**
     * A board is sorted, then truncated, then numbered — in that order.
     *
     * <p>The order of those three steps is the whole of the helper, and each one placed wrongly produces a
     * board that renders. Truncating first spends the whole entries limit on whichever documents the
     * database happened to answer first, and the leaders are exactly the rows that cannot be guessed from
     * the response order — here the leader is written <em>last</em>, so a truncate-first implementation
     * returns the two poorest players. Numbering as it reads would leave a gap wherever a row had been
     * dropped, and the board shows the rank rather than the value.
     *
     * <p>The third and fourth values are far enough apart that the two rows a truncate-first implementation
     * would return cannot be mistaken for the right two out of a tie, and every value is small enough to
     * render plainly, so the cell assertion below reads as the number it is rather than as a suffix.
     */
    @Test
    void sortsThenTruncatesToTheEntriesLimitAndNumbersFromOne() {
        List<PlayerDocumentValues.RankedRow> rows = List.of(
                row(FIRST, 1, 2),
                row(SECOND, 2, 2),
                row(THIRD, 5, 2),
                row(FOURTH, 9, 2));

        List<LeaderboardEntry> entries = PlayerDocumentValues.rankByBigNumber(rows, 2);

        assertEquals(List.of(FOURTH, THIRD), playerIdsOf(entries),
                "the leader is last in the list handed over and must still be rank 1, with the second-richest "
                        + "behind: applying the limit before the sort returns FIRST and SECOND and puts the richest "
                        + "player on the board at no rank at all");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "a board limited to two rows is numbered 1 and 2, so neither the truncation nor anything dropped "
                        + "before it leaves a hole");
        assertEquals(List.of("900", "500"),
                entries.stream().map(LeaderboardEntry::cells).flatMap(List::stream).toList(),
                "each row carries the cells it was built with, so the truncation cannot have swapped a row's value "
                        + "onto its neighbour's rank");
    }

    /**
     * A shorter list than the entries limit yields every row, still numbered 1..N.
     *
     * <p>The other half of the truncation: a helper that took the limit as its own answer would read a
     * four-player board of three as one row, or would pad it with nulls. Nothing else in a board suite can
     * see this, because every other test either exceeds the limit or sets it well above the row count.
     */
    @Test
    void returnsEveryRowWhenFewerSurviveThanTheEntriesLimitAllows() {
        List<LeaderboardEntry> entries = PlayerDocumentValues.rankByBigNumber(List.of(
                row(FIRST, 1, 5),
                row(SECOND, 1, 2)), 10);

        assertEquals(List.of(FIRST, SECOND), playerIdsOf(entries),
                "the entries limit is a ceiling rather than a count: a board of two rows on a ten-row board is two "
                        + "rows, not zero and not ten");
        assertEquals(List.of(1L, 2L), ranksOf(entries),
                "the ranks are the row's place, so they run 1..N over the rows that actually exist");
    }

    /**
     * Tied rows keep the order they were handed over, and both stay on the board.
     *
     * <p>Every magnitude is a tie somewhere — {@code 1E2} and {@code 100} are the same number — so a tie is
     * the normal state of these boards rather than an edge case. {@link List#sort} is documented stable,
     * and that is the property being pinned: a board whose tied rows reshuffle on every refresh is one no
     * player can reason about, and a helper that deduplicated by value would leave a hole in the ranks.
     */
    @Test
    void keepsTiedRowsAsSeparateRowsInTheOrderTheyWereGiven() {
        List<PlayerDocumentValues.RankedRow> rows = List.of(
                row(FIRST, 1, 2),
                row(SECOND, 1, 2),
                row(THIRD, 1, 2));

        List<LeaderboardEntry> entries = PlayerDocumentValues.rankByBigNumber(rows, 10);

        assertEquals(List.of(FIRST, SECOND, THIRD), playerIdsOf(entries),
                "three players holding identical values are three rows in the order they arrived, not one row and "
                        + "not a reshuffle — an unstable sort would pass this only by luck");
        assertEquals(List.of(1L, 2L, 3L), ranksOf(entries),
                "and they are numbered consecutively, because the board renders the rank rather than the value");
    }

    /**
     * The caller's list is left in the order the caller wrote it.
     *
     * <p>Both providers build the row list themselves and then hand it over, and a helper that sorted in
     * place would leave a caller iterating the same list afterwards looking at a board order it never
     * asked for. The copy is cheap next to the ranking and is what lets the argument be treated as the
     * caller's own data rather than the helper's scratch space.
     */
    @Test
    void doesNotReorderTheListItWasGiven() {
        List<PlayerDocumentValues.RankedRow> rows = new ArrayList<>(List.of(
                row(FIRST, 1, 2),
                row(SECOND, 1, 30)));
        List<UUID> before = playerIdsOf(PlayerDocumentValues.rankByBigNumber(rows, 10));

        PlayerDocumentValues.rankByBigNumber(rows, 10);

        assertEquals(List.of(FIRST, SECOND), rows.stream().map(PlayerDocumentValues.RankedRow::playerId).toList(),
                "the ranking works on a copy: sorting the caller's list in place would leave a caller still "
                        + "iterating it looking at the board's order rather than their own");
        assertEquals(List.of(SECOND, FIRST), before,
                "and the answer itself is still the ranked one — the previous assertion alone would be satisfied by "
                        + "a helper that never ranked anything");
    }

}