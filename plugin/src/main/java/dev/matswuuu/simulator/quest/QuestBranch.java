package dev.matswuuu.simulator.quest;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class QuestBranch {

    private String id;
    private String displayName;
    private List<QuestData> quests;

}
