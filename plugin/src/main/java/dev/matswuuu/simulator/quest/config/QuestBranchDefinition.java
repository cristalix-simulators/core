package dev.matswuuu.simulator.quest.config;

import lombok.Data;

import java.util.List;

@Data
public class QuestBranchDefinition {

    private String id;
    private String displayName;
    private List<QuestDefinition> quests;

}
