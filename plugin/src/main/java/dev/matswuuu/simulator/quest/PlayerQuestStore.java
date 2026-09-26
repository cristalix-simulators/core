package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.quest.persistent.QuestDocument;
import lombok.Data;

import java.util.*;

@Data
public class PlayerQuestStore {

    private Map<String, QuestData> quests = new HashMap<>();

    public Optional<QuestData> getQuest(String questId) {
        return Optional.ofNullable(quests.get(questId));
    }

}
