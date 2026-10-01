package dev.matswuuu.simulator.quest.payload;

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
 * <p>It also deliberately carries no {@code BigNumber}. {@code BigNumber} declares only the
 * {@code equals} overloads, never {@code equals(Object)}, so it has identity equality; a payload holding
 * one would compare unequal to an identical copy of itself and the server's HUD change detection would
 * ship {@code sim:update-hud} on every poll. Every field here is a plain value type, so a payload compares
 * by value and the send is skipped while nothing moved. {@code RequirementData} is untouched by this and
 * still carries the menu's {@code BigNumber} values.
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

    private List<Quest> quests = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quest {

        private String id;
        private String displayName;
        private List<Requirement> requirements = new ArrayList<>();
    }

    /** One progress row of a quest. All three values are precomputed on the server and rendered as-is. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Requirement {

        /** {@code RequirementData}'s description display name. */
        private String displayName;

        /** Completion fraction in {@code [0, 1]}; drives the progress bar. */
        private double progress;

        /** The already-formatted, already-colourised completion line. */
        private String progressText;

    }

}
