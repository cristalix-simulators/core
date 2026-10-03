package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.requirement.RequirementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestServiceNormalizeTest {

    private RequirementService requirementService;
    private QuestTestFixture.TestPlayer player;
    private QuestDefinition definition;
    private StatReward reward;
    private QuestService questService;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());

        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        // Reward is abstract; StatReward is concrete and nothing under test calls isAncestorTo,
        // which is the only member that would touch its null Stat.
        reward = new StatReward();

        definition = new QuestDefinition();
        definition.setId("honey-1");
        definition.setDisplayName("Honey");
        definition.setRequirements(Set.of(requirement));
        definition.setRewards(List.of(reward));
        definition.setParents(Collections.emptyList());

        QuestBranchDefinition branch = new QuestBranchDefinition();
        branch.setId("main");
        branch.setDisplayName("Main");
        branch.setQuests(List.of(definition));

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch));

        questService = new QuestService(requirementService, QuestTestFixture.config(config));
    }

    /**
     * {@code QuestData#getRequirements} narrows its own id-keyed map to a {@code Set} for
     * {@code HasRequirements} and the keying has no accessor, so a requirement is found by id rather
     * than by key — which is how {@code QuestServiceClaimTest} asserts the same copy.
     */
    private static boolean hasRequirement(QuestData quest, String requirementId) {
        return quest.getRequirements().stream()
                .anyMatch(requirement -> Objects.equals(requirementId, requirement.getId()));
    }

    /**
     * The stored shape is what comes back from the database, and it carries only the id and the
     * recorded progress — requirements and rewards are config and have to be re-attached, or the
     * quest reads as having no requirements at all.
     */
    @Test
    void normalizeQuests_reattachesRequirementsAndRewards() {
        QuestData stored = new QuestData();
        stored.setId("honey-1");
        stored.getRequirementsProgress().put("gather-honey", new BigNumber(2));
        player.getQuestStore().getQuests().put("honey-1", stored);

        questService.normalizeQuests(player);

        QuestData normalized = player.getQuestStore().getQuest("honey-1").orElseThrow();
        assertTrue(hasRequirement(normalized, "gather-honey"),
                "requirements must be re-attached from config, found: " + normalized.getRequirements());
        assertEquals(List.of(reward), normalized.getRewards(),
                "rewards must be re-attached from config, not left null by a self-assignment");
        assertEquals(2.0, normalized.getRequirementsProgress().get("gather-honey").toDouble(), 1e-9,
                "normalizing must not disturb recorded progress");
    }

    @Test
    void normalizeQuests_picksUpARequirementsChangeFromConfig() {
        QuestData stored = new QuestData();
        stored.setId("honey-1");
        player.getQuestStore().getQuests().put("honey-1", stored);

        QuestTestFixture.TestRequirement added = new QuestTestFixture.TestRequirement();
        added.setId("gather-bees");
        definition.setRequirements(Set.of(added));

        questService.normalizeQuests(player);

        QuestData normalized = player.getQuestStore().getQuest("honey-1").orElseThrow();
        assertTrue(hasRequirement(normalized, "gather-bees"),
                "a requirement added to config after the quest was taken must appear on the next load, found: "
                        + normalized.getRequirements());
    }

    /** A quest whose definition has been deleted from config is warned about, not fatal. */
    @Test
    void normalizeQuests_leavesAnUnknownQuestAlone() {
        QuestData orphan = new QuestData();
        orphan.setId("removed-from-config");
        player.getQuestStore().getQuests().put("removed-from-config", orphan);

        questService.normalizeQuests(player);

        assertTrue(player.getQuestStore().getQuest("removed-from-config").isPresent(),
                "an unrecognised held quest must be left in place rather than dropped");
    }
}