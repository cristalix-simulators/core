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
     *
     * <p>The set keeps {@code PlayerQuestStore#quests}' iteration order, so two saves of an unchanged
     * store produce the same document.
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
        // Deserialisation runs the no-arg constructor, so it runs the field initialiser too, and a
        // document written before quests were persisted — whose "quests" key is absent — deserialises
        // to an empty set rather than a null one. Only a hand-built or hand-edited document can carry
        // an explicit null, and that has to read as "held nothing" rather than throw, or the player
        // cannot load. The two guards below are the same shape one level in, for the same reason:
        // #from is the only writer and it emits neither shape, so a throw here can only come from a
        // corrupt or hand-edited file — and it would escape into PlayerDataLoadEventListener's
        // catch (Exception), which kicks the player.
        if (document.getQuests() == null) {
            return store;
        }
        for (QuestDocument questDocument : document.getQuests()) {
            // A null entry is not a quest, so there is nothing to key it under: questDocument.getId()
            // would dereference it. Dropped rather than thrown over, because a single unreadable row
            // should cost the player that quest and not their whole quest store.
            if (questDocument == null) {
                continue;
            }
            store.getQuests().put(questDocument.getId(), QuestDocument.to(questDocument));
        }
        return store;
    }

}
