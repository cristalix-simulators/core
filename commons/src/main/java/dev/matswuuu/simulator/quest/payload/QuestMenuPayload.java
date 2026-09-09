package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.quest.requirement.QuestRequirement;
import dev.matswuuu.simulator.quest.reward.QuestReward;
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
        private List<QuestRequirement> requirements;
        private List<QuestReward> rewards;

    }

}
