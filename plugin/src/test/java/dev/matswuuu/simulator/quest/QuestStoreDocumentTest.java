package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.persistent.PlayerQuestStoreDocument;
import dev.matswuuu.simulator.quest.persistent.QuestDocument;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestStoreDocumentTest {

    private static QuestData quest(String id, double progress) {
        QuestData quest = new QuestData();
        quest.setId(id);
        Map<String, BigNumber> requirementsProgress = new HashMap<>();
        requirementsProgress.put("gather-honey", new BigNumber(progress));
        quest.setRequirementsProgress(requirementsProgress);
        return quest;
    }

    @Test
    void roundTrip_preservesEveryHeldQuestAndItsProgress() {
        PlayerQuestStore store = new PlayerQuestStore();
        store.getQuests().put("honey-1", quest("honey-1", 3));
        store.getQuests().put("bees-1", quest("bees-1", 7));

        PlayerQuestStore restored = PlayerQuestStoreDocument.to(PlayerQuestStoreDocument.from(store));

        assertEquals(2, restored.getQuests().size(), "every held quest must survive the round trip");
        assertEquals(3.0, restored.getQuest("honey-1").orElseThrow()
                        .getRequirementsProgress().get("gather-honey").toDouble(), 1e-9,
                "recorded progress must survive the round trip");
        assertEquals(7.0, restored.getQuest("bees-1").orElseThrow()
                        .getRequirementsProgress().get("gather-honey").toDouble(), 1e-9,
                "a second quest's progress must survive independently");
    }

    @Test
    void from_emptyStore_writesAnEmptySetRatherThanNull() {
        PlayerQuestStoreDocument document = PlayerQuestStoreDocument.from(new PlayerQuestStore());

        assertNotNull(document.getQuests(), "an empty store must still write a set");
        assertTrue(document.getQuests().isEmpty(), "an empty store must write no quests");
    }

    /**
     * A document written before this field existed carries no {@code quests} key. Deserialisation runs
     * the no-arg constructor, so it runs the field initialiser too and leaves the field at it, but a
     * hand-built or legacy document can carry an explicit null, and a returning player must load as an
     * empty store rather than be kicked.
     */
    @Test
    void to_nullQuestsSet_loadsAsAnEmptyStore() {
        PlayerQuestStoreDocument document = new PlayerQuestStoreDocument();
        document.setQuests(null);

        PlayerQuestStore store = PlayerQuestStoreDocument.to(document);

        assertNotNull(store.getQuests(), "a document without quests must still yield a store");
        assertTrue(store.getQuests().isEmpty(), "a document without quests must load as no quests");
    }

    /**
     * A quest's persisted form carries the id the store is keyed by and the progress recorded against
     * it, which is everything {@link PlayerQuestStoreDocument#to} needs to rebuild the entry.
     * Requirements and rewards are config and are re-attached on load, not persisted.
     */
    @Test
    void questDocument_carriesTheQuestIdAndItsRecordedProgress() {
        QuestDocument document = QuestDocument.from(quest("honey-1", 3));

        assertEquals("honey-1", document.getId(), "the quest id must be persisted");
        assertEquals(1, document.getRequirementsProgress().size(),
                "progress must be persisted");
    }
}
