package dev.matswuuu.simulator.quest.persistent;

import dev.matswuuu.simulator.quest.PlayerQuestStore;
import dev.matswuuu.simulator.quest.QuestData;
import lombok.Data;

import java.util.LinkedHashSet;
import java.util.Set;

@Data
public class PlayerQuestStoreDocument {

    private Set<QuestDocument> quests = new LinkedHashSet<>();

    /**
     * Only the id and the recorded progress are written. Requirements and rewards are config, and
     * {@code QuestService#normalizeQuests} re-attaches them from the current config on load — so
     * persisting them would only let a stale copy survive a config change.
     */
    public static PlayerQuestStoreDocument from(PlayerQuestStore store) {
        PlayerQuestStoreDocument document = new PlayerQuestStoreDocument();
        Set<QuestDocument> quests = new LinkedHashSet<>();
        for (QuestData questData : store.getQuests().values()) {
            quests.add(QuestDocument.from(questData));
        }
        document.setQuests(quests);
        return document;
    }

    public static PlayerQuestStore to(PlayerQuestStoreDocument document) {
        PlayerQuestStore store = new PlayerQuestStore();
        // A document written before quests were persisted carries no set at all. That has to read
        // as "held nothing" rather than throw, or a returning player cannot load.
        if (document.getQuests() == null) {
            return store;
        }
        for (QuestDocument questDocument : document.getQuests()) {
            store.getQuests().put(questDocument.getId(), QuestDocument.to(questDocument));
        }
        return store;
    }
}
