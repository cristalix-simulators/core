package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.menu.GraphNodeSettings;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.Description;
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

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class QuestData {

        private String id;
        private String displayName;
        private List<Requirement> requirements;
        private List<Reward> rewards;
        private List<String> parents;
        private GraphNodeSettings nodeSettings;

        /** Derived, not part of the wire format: a quest is done once every requirement is. */
        public boolean isCompleted() {
            return requirements != null && requirements.stream()
                    .allMatch(requirement -> requirement.getProgress() >= 1);
        }

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Requirement {

        private Description description;
        private double progress;

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Reward {

        private Description description;
        private BigNumber quantity;
        private Display display;

    }

}
