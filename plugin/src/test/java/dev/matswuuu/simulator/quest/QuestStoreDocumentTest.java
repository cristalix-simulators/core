package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.persistent.PlayerQuestStoreDocument;
import dev.matswuuu.simulator.quest.persistent.QuestDocument;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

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
     * A null element inside the set. {@code PlayerQuestStoreDocument#from} is the only writer and never
     * emits one, so this is a hand-edited or corrupt file — but it reaches
     * {@link PlayerDataLoadEventListener}, whose {@code catch (Exception)} kicks the player, so it has to
     * cost that one row rather than the whole load.
     */
    @Test
    void to_aNullQuestEntry_dropsItAndLoadsTheRest() {
        QuestDocument document = QuestDocument.from(quest("honey-1", 3));
        Set<QuestDocument> quests = new LinkedHashSet<>();
        quests.add(document);
        quests.add(null);

        PlayerQuestStoreDocument playerDocument = new PlayerQuestStoreDocument();
        playerDocument.setQuests(quests);

        PlayerQuestStore store = PlayerQuestStoreDocument.to(playerDocument);

        assertEquals(1, store.getQuests().size(), "the unreadable row must not take the readable one with it");
        assertEquals("honey-1", store.getQuest("honey-1").orElseThrow().getId(),
                "the readable quest must still load");
    }

    /**
     * An explicit null progress map on one quest. Deserialisation runs {@link QuestDocument}'s field
     * initialiser for an absent key, so only a hand-edited or corrupt file carries this — and
     * {@code new HashMap<>(null)} would throw straight out of the player load listener, kicking a player
     * over a document that reads as "no progress recorded".
     */
    @Test
    void to_aNullProgressMap_loadsAsNoRecordedProgress() {
        QuestDocument document = new QuestDocument();
        document.setId("honey-1");
        document.setRequirementsProgress(null);

        PlayerQuestStoreDocument playerDocument = new PlayerQuestStoreDocument();
        playerDocument.setQuests(Set.of(document));

        PlayerQuestStore store = PlayerQuestStoreDocument.to(playerDocument);

        assertTrue(store.getQuest("honey-1").orElseThrow().getRequirementsProgress().isEmpty(),
                "an absent progress map must load as no progress rather than throw");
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
