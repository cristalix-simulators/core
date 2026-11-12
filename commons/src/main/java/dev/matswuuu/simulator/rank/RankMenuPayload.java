package dev.matswuuu.simulator.rank;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * The rank menu as the server sends it: the conditions the player can pick on the left and
 * the ranks of the picked condition on the right.
 *
 * <p>The texts are localization payloads rather than plain strings, so the client resolves
 * them against the language the player picked. The numbers that go with them are the
 * progress of the player and the formatted line that shows it.
 */
@NoArgsConstructor
@Data
public class RankMenuPayload {

    public static final String OPEN_RANK_MENU = "sim:op-rank";
    public static final String REQUEST_RANK_MENU = "sim:req-rank";
    public static final String RESPONSE_RANK_MENU = "sim:res-rank";

    /**
     * The request the answer belongs to. The client counts its requests and drops an answer
     * that belongs to one it has already overtaken.
     */
    @SerializedName("requestId")
    private int requestId;
    /** The conditions of the batch, in the order the menu lists them. */
    @SerializedName("conditions")
    private List<ConditionData> conditions;
    /** How many conditions there are in all, which is more than the ones in {@link #conditions} when they come in batches. */
    @SerializedName("total")
    private int total;
    /** The offset the batch in {@link #conditions} starts at. */
    @SerializedName("offset")
    private int offset;
    /** The id of the condition the right block describes. */
    @SerializedName("selectedCondition")
    private String selectedCondition;

    /**
     * Where the player stands with a rank.
     */
    public enum RankState {

        /** The rank is reached. */
        @SerializedName("OBTAINED")
        OBTAINED,
        /** The rank is the one the player is working on. */
        @SerializedName("NEXT")
        NEXT,
        /** The rank is still ahead of the player. */
        @SerializedName("LOCKED")
        LOCKED

    }

    /**
     * A condition the player can pick, with the rank they reached on it and the ranks it
     * has.
     */
    @Data
    public static class ConditionData {

        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        /** The icon of the condition, drawn on the left of its row in the list. */
        @SerializedName("display")
        private Display display;
        /** The metric the ranks of the condition raise, shown under the title of the block. */
        @SerializedName("metric")
        private String metric;
        /** The rank the player reached, zero when they reached none. */
        @SerializedName("rank")
        private int rank;
        /** The name of the reached rank, or of the unranked state when none is reached. */
        @SerializedName("rankName")
        private String rankName;
        /** The bonus the reached rank grants. */
        @SerializedName("bonus")
        private String bonus;
        @SerializedName("progress")
        private double progress;
        @SerializedName("progressText")
        private String progressText;
        /** The ranks of the condition. */
        @SerializedName("ranks")
        private List<RankData> ranks;

    }

    /**
     * One rank of a condition.
     */
    @Data
    public static class RankData {

        @SerializedName("rank")
        private int rank;
        @SerializedName("state")
        private RankState state;
        /** The icon of the rank, drawn in the badge on the left of the row. */
        @SerializedName("display")
        private Display display;
        /** What the rank asks for, empty when the rank asks for nothing. */
        @SerializedName("requirement")
        private String requirement;
        /** The bonus the rank grants. */
        @SerializedName("bonus")
        private String bonus;
        @SerializedName("progress")
        private double progress;
        @SerializedName("progressText")
        private String progressText;

    }

}
