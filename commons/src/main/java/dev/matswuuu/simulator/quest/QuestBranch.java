package dev.matswuuu.simulator.quest;

import lombok.Data;

import java.util.Map;

@Data
public class QuestBranch {

    private String id;
    private String displayName;
    private Map<String, QuestData> quests;

}
