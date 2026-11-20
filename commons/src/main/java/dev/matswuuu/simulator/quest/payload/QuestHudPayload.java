package dev.matswuuu.simulator.quest.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * The quests a player can currently work on, as the quest HUD renders them.
 *
 * <p>Flatter than {@link QuestMenuPayload}: the HUD renders only a display name, a bar fraction and a
 * preformatted line per requirement, so it needs no rewards, parents, or node settings.
 *
 * <p>It also deliberately carries no {@code BigNumber}. {@code BigNumber} is a value type, so a payload holding
 * one would still compare by value and the send would still be skipped while nothing moved - but the client only
 * renders this number, never computes with it, so the field would make it deserialize a {@code BigNumber} on every
 * HUD update to draw text it could have been handed ready-made. That is what the preformatted {@code progressText}
 * is for: the colourised string is built once per player per tick here, on the server that already holds the number,
 * rather than rebuilt by each client every time it renders. Every field here is a plain value type, so the payload
 * compares by value and {@code RequirementData}, which the quest menu reads, is untouched by this and still carries
 * the menu's {@code BigNumber} values.
 *
 * <p>Requirement order is stable because the server sorts by requirement id before emitting - see
 * {@code QuestHudProvider}.
 *
 * <p>Gson constructs nested types through their no-arg constructors and overwrites only the fields
 * actually present in the JSON, so a partial or older payload decodes with zeroed/absent fields instead of
 * failing. The provider must therefore always emit all three keys of a {@link Requirement}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestHudPayload {

    /**
     * Key under which this payload travels inside the {@code data} map of {@code UpdateHudPayload}.
     *
     * <p>Unlike the sibling payload constants ({@code QuestMenuPayload.OPEN_MENU},
     * {@code GuideHudPayload.CHANNEL}) this one is deliberately <b>not</b> {@code sim:}-prefixed: it is a
     * field name inside the {@code sim:update-hud} payload, not a message channel of its own. Adding the
     * prefix for consistency with those constants would silently break the match against the id the
     * client registers its HUD updater under.
     */
    public static final String KEY = "quest-hud";

    @SerializedName("quests")
    private List<Quest> quests = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quest {

        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("requirements")
        private List<Requirement> requirements = new ArrayList<>();
    }

    /** One progress row of a quest. All three values are precomputed on the server and rendered as-is. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Requirement {

        /** {@code RequirementData}'s description display name. */
        @SerializedName("displayName")
        private String displayName;

        /** Completion fraction in {@code [0, 1]}; drives the progress bar. */
        @SerializedName("progress")
        private double progress;

        /** The already-formatted, already-colourised completion line. */
        @SerializedName("progressText")
        private String progressText;

    }

}
