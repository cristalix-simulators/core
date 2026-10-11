package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.menu.GraphNodeSettings;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class QuestMenuPayload {

    public static final String OPEN_MENU = "sim:quest-open";

    private List<QuestBranch> branches;
    private MenuBackgroundSettings settings;

    /** The branch to open when the menu comes up, matched against {@link QuestBranch#getId()}; null opens the first branch. */
    private String branchId;

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class QuestBranch {

        private String id;
        private String displayName;
        private Map<String, QuestData> quests;
        /**
         * Whether the player has met the requirements the branch is gated on, resolved on the
         * server. The client renders an unavailable branch dimmed and never opens one.
         *
         * <p>Not to be read as {@code GraphNodeState.AVAILABLE}, which is the neighbouring
         * meaning of the same word: that one is a quest whose parents are all done, decided per
         * quest node from the branch this flag is about.
         */
        private boolean available;

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class QuestData {

        private String id;
        private String displayName;
        private List<RequirementData> requirements;
        private List<Reward> rewards;
        private List<String> parents;
        private GraphNodeSettings nodeSettings;

        /**
         * Whether the player has taken this quest, resolved server-side from their
         * {@code PlayerQuestStore}.
         *
         * <p>Absent from a payload written before this field existed, and Gson decodes a missing key
         * to {@code false} rather than failing, so an older server's payload reads as "nothing
         * accepted": no node renders as {@code PARTIAL} and every quest falls back to the
         * parent-availability rule.
         */
        private boolean accepted;

        /**
         * Derived, not part of the wire format: a quest is done once every requirement is.
         *
         * <p>An empty requirement list reads as unfinished, not as vacuously finished. It does not mean
         * the quest has no requirements - it means they could not be resolved: the server's
         * {@code QuestDefinition#requirements} is {@code @NotEmpty}, so a quest that resolved
         * successfully always carries at least one row, and the only ways to arrive here with none are
         * a config whose requirement entries were all dropped and the placeholder the server substitutes
         * for a quest it failed to resolve. Reading either as complete is what makes the menu advertise
         * a quest the server then refuses every click on with {@code PARENT_INCOMPLETE}, and {@code
         * QuestService#isCompleted} answers {@code false} for the same input.
         */
        public boolean isCompleted() {
            return requirements != null && !requirements.isEmpty() && requirements.stream()
                    .allMatch(requirement -> requirement.getProgress() >= 1);
        }

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Reward {

        private RewardDescription description;
        private BigNumber quantity;
        private Display display;

    }

}
