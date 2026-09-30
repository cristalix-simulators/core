package dev.matswuuu.simulator.quest.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class QuestConfig {

    @NotEmpty
    private List<@Valid QuestBranchDefinition> branches;
    private QuestMenuSettings menuSettings = new QuestMenuSettings();

    private final Map<String, QuestDefinition> questCache = new HashMap<>();

    public void setBranches(List<QuestBranchDefinition> branches) {
        this.branches = branches;
        for (QuestBranchDefinition branch : branches) {
            for (QuestDefinition quest : branch.getQuests()) {
                questCache.put(quest.getId(), quest);
            }
        }
    }

    public QuestDefinition getQuestDefinition(String questId) {
        return questCache.get(questId);
    }

}
