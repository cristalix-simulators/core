package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestRequirementDelegateListenerTest {

    private static final String REQUIREMENT_ID = "gather-honey";
    private static final String QUEST_ID = "honey-1";
    private static final String OTHER_QUEST_ID = "bees-1";
    private static final String OTHER_REQUIREMENT_ID = "hive-frames";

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

    private QuestTestFixture.TestRequirement requirement(String id) {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(id);
        return requirement;
    }

    private QuestData otherQuest() {
        QuestData other = new QuestData();
        other.setId(OTHER_QUEST_ID);
        player.getQuestStore().getQuests().put(OTHER_QUEST_ID, other);
        return other;
    }

    private static List<String> offeredIds(Collection<Requirement> offered) {
        return offered.stream().map(Requirement::getId).toList();
    }

    /**
     * The map is keyed by requirement id, and that is the key
     * {@code QuestRequirementContext.HANDLER#getCompleted} reads. Writing the quest id instead
     * stores progress nothing can ever look up, so a held quest would sit at zero forever.
     */
    @Test
    void addProgress_storesUnderTheRequirementId() {
        delegate.addProgress(context(), requirement(REQUIREMENT_ID), new BigNumber(3));

        assertTrue(quest.getRequirementsProgress().containsKey(REQUIREMENT_ID),
                "progress must be keyed by requirement id, found: "
                        + quest.getRequirementsProgress().keySet());
        assertEquals(3.0, quest.getRequirementsProgress().get(REQUIREMENT_ID).toDouble(), 1e-9,
                "the recorded amount must be the one that was added");
    }

    /** A quest id must not appear as a progress key, which is what the defect produced. */
    @Test
    void addProgress_neverStoresUnderTheQuestId() {
        delegate.addProgress(context(), requirement(REQUIREMENT_ID), new BigNumber(3));

        assertFalse(quest.getRequirementsProgress().containsKey(QUEST_ID),
                "progress must never be keyed by quest id, found: "
                        + quest.getRequirementsProgress().keySet());
    }

    /**
     * {@code AbstractRequirementListener#onCompleted} hands one context to every requirement
     * {@code getRequirements} offers, and {@code addProgress} credits {@code context.getQuest()} —
     * so offering a second held quest's requirements would write their ids into this quest's progress
     * map and leave that quest where it was. The offer is therefore scoped to the context's quest.
     */
    @Test
    void getRequirements_offersOnlyTheContextQuestsRequirements() {
        QuestData other = otherQuest();
        quest.setRequirements(Collections.singletonMap(REQUIREMENT_ID, requirement(REQUIREMENT_ID)));
        other.setRequirements(Collections.singletonMap(OTHER_REQUIREMENT_ID, requirement(OTHER_REQUIREMENT_ID)));

        List<String> offered = offeredIds(delegate.getRequirements(new QuestRequirementContext(player, quest)));

        assertEquals(List.of(REQUIREMENT_ID), offered,
                "only the context quest's requirement may be offered; another held quest's would be "
                        + "credited to the wrong quest");
    }

    /**
     * {@code QuestMenu} and {@code QuestHudProvider} both build a context with {@code orElse(null)}
     * for a quest the player does not hold, and {@code addProgress} could credit nothing for it, so
     * such a context offers nothing rather than throwing.
     */
    @Test
    void getRequirements_contextWithoutAQuest_offersNothing() {
        // The held quest carries a requirement, so an implementation that read the store instead of
        // the context's null quest would offer one here and fail.
        quest.setRequirements(Collections.singletonMap(REQUIREMENT_ID, requirement(REQUIREMENT_ID)));

        Collection<Requirement> offered = delegate.getRequirements(new QuestRequirementContext(player, null));

        assertTrue(offered.isEmpty(), "a context with no quest has no requirements to offer, found: "
                + offeredIds(offered));
    }
}
