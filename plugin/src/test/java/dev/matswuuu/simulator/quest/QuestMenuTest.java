package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the quest menu's containment: one malformed quest costs that quest's row, not the whole push.
 *
 * <p>Reachable from a channel any client can write to. {@code ClaimQuestPayloadListener} calls
 * {@link QuestMenu#open} straight after {@code QuestService#claim} has already accepted the quest and put it
 * in the store, so a throw here leaves a quest the player holds but cannot see: no payload is sent, the node
 * still reads AVAILABLE, the next click is refused as ALREADY_ACCEPTED, and no later entry point re-pushes
 * what the throw swallowed.
 *
 * <p>Every test drives the real {@code open} rather than one quest's resolver, because the property is about
 * the loop: what a single quest's failure costs is decided by where the catch sits, and no per-quest
 * assertion can see that.
 */
class QuestMenuTest {

    private final QuestTestFixture.TestPlayer player = new QuestTestFixture.TestPlayer(UUID.randomUUID());

    private final QuestTestFixture.RecordingMessageService messages =
            new QuestTestFixture.RecordingMessageService();

    @Test
    void open_resolvesEveryQuestOfABranch() {
        // The healthy baseline each containment test is read against: a placeholder carries no requirement
        // rows, which is indistinguishable from a resolved quest unless the resolved one is known to differ.
        QuestMenuPayload payload = push(branch(quest("root", Set.of(requirement("gather-honey")),
                Collections.emptyList())), healthyHandler());

        assertEquals(1, quest(payload, "root").getRequirements().size(),
                "a resolvable quest must carry its requirement row");
    }

    /**
     * A {@code value: 0} target. {@code BigNumberRequirement#value} is {@code @NotNull} with no
     * {@code @Positive}, so validation accepts it and {@code RequirementHandler#getProgress} reaches
     * {@code completed.copy().divide(required)} with a zero divisor, which {@code BigNumber#divide} rejects.
     */
    @Test
    void open_keepsAQuestWhoseRequirementTargetIsZero() {
        QuestMenuPayload payload = push(
                branch(quest("zero-target", Set.of(requirement("gather-honey")), Collections.emptyList())),
                QuestTestFixture.handler(BigNumber.ZERO, new BigNumber(10)));

        QuestMenuPayload.QuestData row = quest(payload, "zero-target");
        assertTrue(row.getRequirements().isEmpty(),
                "a quest whose target cannot be divided by shows no requirement, found: "
                        + row.getRequirements());
        assertTrue(row.getRewards().isEmpty(), "and no rewards, which were never resolved either");
    }

    /**
     * A null element in {@code requirements}. The element type is annotated {@code @Valid} with no
     * {@code @NotNull}, so validation accepts it; {@code GenericUtils#match} skips a null argument, so it
     * reaches the handler as though it matched, and the handler dereferences it the way a real one does.
     */
    @Test
    void open_keepsAQuestWhoseRequirementListHoldsANullEntry() {
        Set<Requirement> requirements = new HashSet<>();
        requirements.add(requirement("gather-honey"));
        requirements.add(null);

        QuestMenuPayload payload = push(
                branch(quest("null-requirement", requirements, Collections.emptyList())),
                QuestTestFixture.nullEntryHandler());

        assertTrue(quest(payload, "null-requirement").getRequirements().isEmpty(),
                "a quest whose requirement list holds a null must still reach the payload");
    }

    /**
     * A null element in {@code rewards}. {@code RewardService#findHandler} resolves on the pair and every
     * handler dereferences the reward, so a null one throws there — and {@code QuestService#applyDefinition}
     * deliberately carries such an entry onto the stored quest rather than dropping it, so the menu really
     * does meet one.
     */
    @Test
    void open_keepsAQuestWhoseRewardsHoldANullEntry() {
        List<Reward> rewards = new ArrayList<>();
        rewards.add(null);

        QuestMenuPayload payload = push(branch(quest("null-reward", Set.of(requirement("gather-honey")), rewards)),
                healthyHandler());

        assertTrue(quest(payload, "null-reward").getRequirements().isEmpty(),
                "a quest whose rewards hold a null must still reach the payload");
    }

    /**
     * A placeholder keeps the layout the client draws the node from, and says whether the player already holds
     * the quest. {@code accepted} matters most: a quest they have taken must not render AVAILABLE and offer
     * the second click the server would refuse, which is the dead end this containment removes.
     */
    @Test
    void open_reportsATakenQuestItCouldNotResolve() {
        QuestData held = new QuestData();
        held.setId("zero-target");
        held.setRequirements(Collections.singletonMap("gather-honey", requirement("gather-honey")));
        player.getQuestStore().getQuests().put("zero-target", held);

        QuestMenuPayload payload = push(
                branch(quest("zero-target", Set.of(requirement("gather-honey")), Collections.emptyList())),
                QuestTestFixture.handler(BigNumber.ZERO, new BigNumber(10)));

        QuestMenuPayload.QuestData row = quest(payload, "zero-target");
        assertTrue(row.isAccepted(),
                "a quest the player holds must read as taken even when its requirements could not resolve");
        assertNotNull(row.getNodeSettings(), "and must still carry the layout its node is drawn from");
    }

    /**
     * The other half of that property: the rest of the push is unaffected. Asserting the placeholder alone
     * would pass on a menu that had lost every other quest to the same throw.
     */
    @Test
    void open_stillSendsTheWholeMenuAroundARequirementlessQuest() {
        QuestMenuPayload payload = push(branch(
                quest("root", Collections.emptySet(), Collections.emptyList()),
                quest("child", Set.of(requirement("gather-honey")), Collections.emptyList())),
                healthyHandler());

        Map<String, QuestMenuPayload.QuestData> quests = payload.getBranches().get(0).getQuests();
        assertEquals(2, quests.size(), "one quest must not cost the menu its other rows");
        assertEquals(1, quests.get("child").getRequirements().size(),
                "and the quest beside it must still be resolved");
    }

    /** A target that divides: one requirement, resolved at half. */
    private RequirementHandler<?, ?> healthyHandler() {
        return QuestTestFixture.handler(new BigNumber(10), new BigNumber(5));
    }

    /** Builds the menu over one branch and returns the payload the push carried. */
    @SafeVarargs
    private final QuestMenuPayload push(QuestBranchDefinition branchDefinition,
                                        RequirementHandler<?, ?>... handlers) {
        RequirementService requirementService = new RequirementService();
        for (RequirementHandler<?, ?> handler : handlers) {
            requirementService.registerHandler(handler);
        }
        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branchDefinition));
        QuestService questService = new QuestService(requirementService, QuestTestFixture.config(config));

        new QuestMenu(questService, requirementService, new RewardService(), messages).open(player);

        Object payload = messages.payload();
        assertNotNull(payload, "the menu must have been pushed, not swallowed by a throw");
        return (QuestMenuPayload) payload;
    }

    private QuestBranchDefinition branch(QuestDefinition... quests) {
        QuestBranchDefinition branchDefinition = new QuestBranchDefinition();
        branchDefinition.setId("main");
        branchDefinition.setDisplayName("Main");
        branchDefinition.setQuests(List.of(quests));
        return branchDefinition;
    }

    private QuestDefinition quest(String id, Set<Requirement> requirements, List<Reward> rewards) {
        QuestDefinition definition = new QuestDefinition();
        definition.setId(id);
        definition.setDisplayName(id);
        definition.setRequirements(requirements);
        definition.setRewards(rewards);
        definition.setParents(Collections.emptyList());
        return definition;
    }

    private QuestTestFixture.TestRequirement requirement(String id) {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(id);
        return requirement;
    }

    private QuestMenuPayload.QuestData quest(QuestMenuPayload payload, String questId) {
        Map<String, QuestMenuPayload.QuestData> quests = payload.getBranches().get(0).getQuests();
        assertTrue(quests.containsKey(questId),
                "quest " + questId + " must still reach the payload, found: " + quests.keySet());
        return quests.get(questId);
    }

}