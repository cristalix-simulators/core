package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.quest.QuestData;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class QuestBranchDefinition {

    private String id;
    private String displayName;
    private List<QuestDefinition> quests;

}
