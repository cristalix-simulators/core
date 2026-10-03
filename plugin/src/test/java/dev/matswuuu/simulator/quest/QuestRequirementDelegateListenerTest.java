package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestRequirementDelegateListenerTest {

    private static final String REQUIREMENT_ID = "gather-honey";
    private static final String QUEST_ID = "honey-1";

    private QuestRequirementDelegateListener delegate;
    private QuestTestFixture.TestPlayer player;
    private QuestData quest;

    @BeforeEach
    void setUp() {
        delegate = new QuestRequirementDelegateListener();
        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());
        quest = new QuestData();
        quest.setId(QUEST_ID);
        player.getQuestStore().getQuests().put(QUEST_ID, quest);
    }

    private QuestRequirementContext context() {
        return new QuestRequirementContext(player, quest);
    }

    private QuestTestFixture.TestRequirement requirement() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(REQUIREMENT_ID);
        return requirement;
    }

    /**
     * The map is keyed by requirement id, and that is the key
     * {@code QuestRequirementContext.HANDLER#getCompleted} reads. Writing the quest id instead
     * stores progress nothing can ever look up, so a held quest would sit at zero forever.
     */
    @Test
    void addProgress_storesUnderTheRequirementId() {
        delegate.addProgress(context(), requirement(), new BigNumber(3));

        assertTrue(quest.getRequirementsProgress().containsKey(REQUIREMENT_ID),
                "progress must be keyed by requirement id, found: "
                        + quest.getRequirementsProgress().keySet());
        assertEquals(3.0, quest.getRequirementsProgress().get(REQUIREMENT_ID).toDouble(), 1e-9,
                "the recorded amount must be the one that was added");
    }

    /** A quest id must not appear as a progress key, which is what the defect produced. */
    @Test
    void addProgress_neverStoresUnderTheQuestId() {
        delegate.addProgress(context(), requirement(), new BigNumber(3));

        assertTrue(quest.getRequirementsProgress().getOrDefault(QUEST_ID, BigNumber.ZERO).toDouble() == 0,
                "progress must never be keyed by quest id");
    }

    @Test
    void getRequirements_collectsTheRequirementsOfEveryHeldQuest() {
        QuestRequirementContext context = context();
        quest.setRequirements(Collections.singletonMap(REQUIREMENT_ID, requirement()));

        assertEquals(1, delegate.getRequirements(context).size(),
                "a held quest's requirements must be offered to the requirement service");
    }
}
