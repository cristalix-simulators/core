package dev.matswuuu.simulator.leaderboard.provider;

import dev.matswuuu.simulator.leaderboard.Leaderboard;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardColumnDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import ru.cristalix.core.database.document.IDocument;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reads plain and {@link BigNumber}-shaped values out of a stored player document, and holds the one
 * {@link BigNumber} ordering rule both ranking providers share.
 *
 * <p>Exists because two providers need the same things and none of them can be written twice.
 * {@link PlayerLeaderboardDataProvider} reads a column's {@link LeaderboardColumnDefinition#getPath()}
 * from the player document, and {@link PlayerResourceLeaderboardDataProvider} reads a resource's value
 * out of one element of that document's inventory array. Both arrive at the same leaf — a mantissa and
 * an exponent — and both have to survive a document whose leaf is missing, malformed or not a number,
 * because a leaderboard refresh that throws costs the whole board its rows for a cycle. The same two
 * providers then rank those values, and a {@link BigNumber} cannot be ranked by the database at all,
 * so the ordering is here too: {@link #BY_VALUE_DESCENDING} and {@link #rankByBigNumber} are the whole
 * of it, and there is one comparison rule in this codebase rather than one per call site.
 *
 * <p><b>Paths are walked segment by segment.</b>
 * {@link ru.cristalix.core.database.document.IDocument#get(String, Class)} is a plain lookup in the
 * top-level map — the whole of it is {@code data.get(key)} — so on a real {@code MongoDocument} over a
 * nested document {@code get("a.b", Number.class)} answers {@code null} for a value that is genuinely
 * there. A single dotted {@code get} would therefore render every nested column blank with no error,
 * and that is why {@link #parentAt} exists rather than a one-line {@code get(path)}.
 */
final class PlayerDocumentValues {

    /**
     * The stored {@code BigNumberDocument} shape: {@code double mantissa}, {@code long exponent}.
     *
     * <p>Named as the stored field names are, because that is what is in the document — the reading is
     * of stored data, not of a Java type.
     */
    private static final String MANTISSA_FIELD = "mantissa";

    private static final String EXPONENT_FIELD = "exponent";

    private static final String PATH_SEPARATOR_REGEX = "\\.";

    /**
     * Descending numeric order for a {@link BigNumber}, which is {@code (exponent desc, mantissa desc)}.
     *
     * <p><b>Why exponent strictly dominates.</b> {@link BigNumber}'s constructor normalises the pair it
     * is given: it divides the mantissa by ten and raises the exponent until the mantissa is under ten,
     * then multiplies and lowers it until it is at least one. So the exponent is the magnitude and the
     * mantissa is only the leading digits <em>within</em> one magnitude — every mantissa is below ten and
     * every exponent gap outweighs every mantissa. That makes {@code 1E18} outrank {@code 9E17}: 18 beats
     * 17 even though 1.0 is the smaller mantissa. An order by mantissa first puts {@code 1E18} behind
     * {@code 9E17}, which is a board that renders in the expected shape and is wrong.
     *
     * <p><b>Delegated to {@link BigNumber#compareTo} rather than spelled out here.</b> That method already
     * compares exponent before mantissa, handles the zero sentinel — which carries no comparable
     * exponent and must be ranked by sign alone — and handles negatives. Writing the comparison out
     * again would be a second rule that could drift from the first, and would have to re-derive all three
     * of those cases.
     *
     * <p><b>Never by {@code double}.</b> {@link BigNumber#toDouble()} collapses everything past roughly
     * {@code 1.8e308} onto {@link Double#POSITIVE_INFINITY}, and {@link BigNumber} values are exactly the
     * things that go that far: a money board holds {@code 1E400}, so converting to sort would order the
     * richest players on the board arbitrarily among themselves.
     */
    static final Comparator<BigNumber> BY_VALUE_DESCENDING = Comparator.<BigNumber>naturalOrder().reversed();

    private PlayerDocumentValues() {
    }

    /**
     * The plain number at a dotted path, or {@code null} when it is absent or not a number.
     *
     * <p>The {@link Number} check is what keeps a non-numeric leaf out of
     * {@link dev.matswuuu.simulator.leaderboard.LeaderboardFormat#format(Number)}, which takes a
     * {@link Number} and dereferences it immediately. A map-valued path such as {@code statistics} or
     * {@code purchasedDonate} is therefore a blank cell rather than a crash, which is the only safe
     * outcome — the board carries on being written either way.
     */
    static Number numberAt(IDocument document, String path) {
        String[] segments = path.split(PATH_SEPARATOR_REGEX);
        IDocument parent = parentAt(document, segments);
        return parent == null ? null : parent.get(segments[segments.length - 1], Number.class);
    }

    /**
     * The {@link BigNumber} at a dotted path, or {@code null} when it is absent or malformed.
     *
     * <p>Malformed means either half of the {@code {mantissa, exponent}} pair is missing or is not a
     * number. Neither half is defaulted: a missing exponent read as {@code 0} would render
     * {@code 1E18} as {@code 1}, which is a plausible-looking number rather than the blank that
     * "this document does not hold a BigNumber here" has to be.
     *
     * <p>Built through {@link BigNumber#BigNumber(double, long)} and converted with
     * {@link BigNumber#toDouble()} rather than by multiplying the pair out here, so the composition and
     * the overflow behaviour are the authoritative class's and not a second copy of them.
     */
    static BigNumber bigNumberAt(IDocument document, String path) {
        String[] segments = path.split(PATH_SEPARATOR_REGEX);
        IDocument parent = parentAt(document, segments);
        return parent == null ? null : bigNumber(parent.getDocument(segments[segments.length - 1]));
    }

    /**
     * Composes one {@code {mantissa, exponent}} document, or {@code null} when it is not one.
     *
     * <p>Separate from {@link #bigNumberAt} so that reaching the document and composing it are two
     * steps: a path has to be walked to find the value document and a located array element does not.
     */
    private static BigNumber bigNumber(IDocument value) {
        if (value == null) {
            return null;
        }
        Number mantissa = value.get(MANTISSA_FIELD, Number.class);
        Number exponent = value.get(EXPONENT_FIELD, Number.class);
        if (mantissa == null || exponent == null) {
            return null;
        }
        return new BigNumber(mantissa.doubleValue(), exponent.longValue());
    }

    /**
     * The sub-document the path's last segment sits in, or {@code null} when any earlier segment is
     * missing or is not a document.
     *
     * <p>One walk for every read, so the plain-number and {@link BigNumber} paths cannot come to
     * disagree about what "the same path" resolves to — the two differ only in what they do with the
     * segment that walk stopped short of.
     *
     * <p>{@link IDocument#getDocument(String)} answers {@code null} rather than throwing for a value
     * that is not a map, which is what makes an absent segment and a wrongly-typed one the same answer
     * here: neither is a value this column can show.
     */
    private static IDocument parentAt(IDocument document, String[] segments) {
        IDocument current = document;
        for (int i = 0; i < segments.length - 1; i++) {
            current = current.getDocument(segments[i]);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    /**
     * One element of a stored array, as a document, or {@code null} when the element is neither.
     *
     * <p>{@link IDocument} has no list accessor — no method anywhere on it returns a {@code List} — so
     * an array comes back as whatever the JSON parser produced, which on a document loaded with
     * {@code createDocument().fromJson(...)} is a {@code List} of plain {@code Map}s (Gson's
     * {@code LinkedTreeMap}), not of documents. {@code fromObject} is what turns one of those into an
     * {@link IDocument}, and it accepts an {@code IDocument} unchanged as well, so both runtime shapes
     * go through the same call and the caller never has to ask which it was handed.
     *
     * <p>Anything else answers {@code null} rather than being converted: {@code fromObject} round-trips
     * through JSON, so a hand-edited element holding a bare string would throw inside it — inside the
     * board refresh, once per pass, for a row that could never render anyway.
     */
    static IDocument elementAsDocument(Object element, IDocument section) {
        if (element instanceof IDocument document) {
            return document;
        }
        if (element instanceof Map<?, ?>) {
            return section.createInstance().fromObject(element);
        }
        return null;
    }

    /**
     * The board a Java-side ranking pass returns: {@code rows} ordered by value descending, truncated to
     * {@code entriesLimit} and numbered 1..N over the rows that survive.
     *
     * <p>One implementation for both ranking providers, because the arithmetic is the whole of it and
     * two copies is two opportunities for the copy to be the one that is wrong. Neither provider may
     * skip it: the database cannot order these values (see
     * {@link PlayerLeaderboardDataProvider#loadEntries(Leaderboard)}), so this is the only place the
     * board's order is decided.
     *
     * <p><b>The argument is not modified.</b> The list is copied before sorting, so a caller that wants
     * to keep its own rows in the order it collected them can still see them afterwards — which is also
     * what lets both providers build the list while they drop their unrankable rows and hand the whole
     * thing over in one call.
     */
    static List<LeaderboardEntry> rankByBigNumber(List<RankedRow> rows, int entriesLimit) {
        // Stable, so players holding exactly equal values keep the order the rows arrived in rather than
        // an arbitrary one: a board whose tied rows reshuffle every refresh is a board nobody can reason
        // about. List#sort is documented stable, which is why this is a sort and not a stream.
        List<RankedRow> ranked = new ArrayList<>(rows);
        ranked.sort(Comparator.comparing(RankedRow::value, BY_VALUE_DESCENDING));
        int limit = Math.min(entriesLimit, ranked.size());
        List<LeaderboardEntry> entries = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) {
            RankedRow row = ranked.get(i);
            // Ranks run 1..N over the rows that survive, assigned after the truncation: a board limited to
            // ten rows has ten ranks, not a gap where the eleventh would have been, and a row dropped for
            // an unrecoverable id or an uncomposable value must not leave a hole either.
            entries.add(new LeaderboardEntry(row.playerId(), i + 1L, row.cells()));
        }
        return entries;
    }

    /**
     * One document's row before it has a rank: who it belongs to, what its ranking value was, and the
     * cells every served column rendered.
     *
     * <p>The cells are rendered before the sort rather than after, so the ordering key is the
     * {@link BigNumber} rather than anything read back out of a formatted string — a formatted value is
     * a rendering chosen by the column, and ordering by it would make the board depend on its own
     * formatting.
     *
     * <p>Package-private rather than a third file, because there is no behaviour here: it exists so the
     * two ranking providers agree on what a row is before {@link #rankByBigNumber} decides where it goes.
     */
    record RankedRow(UUID playerId, BigNumber value, List<String> cells) {
    }

}
