package dev.matswuuu.simulator.quest.persistent;

import dev.matswuuu.simulator.quest.PlayerQuestStore;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class PlayerQuestStoreDocument {

    private Set<QuestDocument> quests = new HashSet<>();

    public static PlayerQuestStoreDocument from(PlayerQuestStore store) {
        PlayerQuestStoreDocument document = new PlayerQuestStoreDocument();
//        document.setCompletedQuestIds(new HashSet<>(store.getCompletedQuestIds()));
        return document;
    }

    public static PlayerQuestStore to(PlayerQuestStoreDocument document) {
        PlayerQuestStore store = new PlayerQuestStore();
//        if (document.getCompletedQuestIds() != null) {
//            store.setCompletedQuestIds(new HashSet<>(document.getCompletedQuestIds()));
//        }
        return store;
    }

}
