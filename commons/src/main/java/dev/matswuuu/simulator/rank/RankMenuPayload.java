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

    /** The conditions the player can pick, in the order the menu lists them. */
    @SerializedName("conditions")
    private List<ConditionData> conditions;
    /** The id of the condition the ranks below belong to. */
    @SerializedName("selectedCondition")
    private String selectedCondition;
    /** The ranks of the selected condition. */
    @SerializedName("ranks")
    private List<RankData> ranks;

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
     * A condition the player can pick, with the rank they reached on it.
     */
    @Data
    public static class ConditionData {

        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        /** The metric the ranks of the condition raise, shown under the title of the block. */
        @SerializedName("metric")
        private String metric;
        /** The rank the player reached, zero when they reached none. */
        @SerializedName("rank")
        private int rank;
        /** The bonus the reached rank grants. */
        @SerializedName("bonus")
        private String bonus;
        @SerializedName("progress")
        private double progress;
        @SerializedName("progressText")
        private String progressText;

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
