package dev.matswuuu.simulator.quest;

import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class PlayerQuestStore {

    private Set<String> completedQuestIds = new HashSet<>();

    public boolean isCompleted(String questId) {
        return completedQuestIds.contains(questId);
    }

    public boolean markCompleted(String questId) {
        return completedQuestIds.add(questId);
    }

}
