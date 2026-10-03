package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.QuestService.ClaimResult;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestServiceClaimTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    private RequirementService requirementService;
    private QuestTestFixture.TestPlayer player;
    private QuestService questService;
    private QuestBranchDefinition branch;
    private QuestDefinition root;
    private QuestDefinition child;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        player = new QuestTestFixture.TestPlayer(PLAYER_ID);

        root = new QuestDefinition();
        root.setId("root");
        root.setDisplayName("Root");
        root.setParents(Collections.emptyList());
        // QuestDefinition#requirements and #rewards carry @NotEmpty but no initialiser. Validation runs on a
        // config load, which a hand-built definition never goes through, so both fields start null.
        // applyDefinition reads each, so leaving them out would fail the test that forgot them rather
        // than the line that should.
        root.setRequirements(Collections.emptySet());
        root.setRewards(Collections.emptyList());

        child = new QuestDefinition();
        child.setId("child");
        child.setDisplayName("Child");
        child.setParents(List.of("root"));
        child.setRequirements(Collections.emptySet());
        child.setRewards(Collections.emptyList());

        branch = new QuestBranchDefinition();
        branch.setId("main");
        branch.setDisplayName("Main");
        branch.setQuests(List.of(root, child));

        QuestConfig config = new QuestConfig();
        // setBranches, not addBranches: it is what fills the private cache getQuestDefinition reads.
        config.setBranches(List.of(branch));

        questService = new QuestService(requirementService, QuestTestFixture.config(config));
    }

    private void completeRequirements() {
        requirementService.registerHandler(QuestTestFixture.handler(new BigNumber(10), new BigNumber(10)));
    }

    private void incompleteRequirements() {
        requirementService.registerHandler(QuestTestFixture.handler(new BigNumber(10), BigNumber.ZERO));
    }

    private static QuestData questRequiring(String requirementId) {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(requirementId);
        QuestData quest = new QuestData();
        quest.setId("q");
        quest.setRequirements(Collections.singletonMap(requirementId, requirement));
        return quest;
    }

    @Test
    void accepts_aQuestWithNoParents() {
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a parentless quest in an open branch is always available");
    }

    @Test
    void accepts_storesRequirementsAndRewards() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        root.setRequirements(Set.of(requirement));
        // Reward is abstract, so a test needs a concrete type. StatReward needs a Stat for
        // isAncestorTo, which nothing here calls, so it is constructed bare.
        StatReward reward = new StatReward();
        // A mutable list, because that is what Jackson hands the config loader, and because
        // List.copyOf hands an already-immutable source straight back: given List.of(...) it would
        // return the very same instance and the identity assertion below would prove nothing.
        root.setRewards(new ArrayList<>(List.of(reward)));

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a parentless quest must be accepted");

        QuestData stored = player.getQuestStore().getQuest("root").orElseThrow();
        assertEquals("root", stored.getId(), "the stored quest must carry its id");
        // QuestData#getRequirements narrows its own id-keyed map to a Set for HasRequirements, and
        // the keying itself has no accessor, so the copy is checked as a set. Requirement equality is
        // by id, which pins that the definition's id travelled with the requirement.
        assertEquals(Set.of(requirement), stored.getRequirements(),
                "the definition's requirements must be copied onto the stored quest, found: "
                        + stored.getRequirements());
        assertEquals(List.of(reward), stored.getRewards(),
                "the definition's rewards must be copied onto the stored quest");
        // Reference comparison, because the equality above cannot tell a copy from an alias: Reward is
        // @Data and compares by value. A reload installs a new object graph rather than mutating the
        // old one, so an alias would be orphaned rather than re-pointed and reads would be identical.
        // What an alias does hand out is the config's own mutable list, through
        // QuestData#getRewards to every player, so any future in-place edit of a config-owned rewards
        // list would reach into stored player data.
        assertNotSame(root.getRewards(), stored.getRewards(),
                "the stored rewards must not be the config's own list instance");
    }

    /**
     * A rewards entry written as a bare "-" parses to null and nothing in plugin turns it away at
     * load. Both the claim and the load path run through applyDefinition, and neither may fail over a
     * malformed config row, so the entry has to be carried rather than throw — which also means it
     * must not be quietly filtered out on the way.
     */
    @Test
    void accepts_aQuestWhoseRewardsListHoldsANullEntry() {
        List<Reward> rewards = new ArrayList<>();
        rewards.add(new StatReward());
        rewards.add(null);
        root.setRewards(rewards);

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a null reward entry must not stop the quest being given");

        QuestData stored = player.getQuestStore().getQuest("root").orElseThrow();
        assertEquals(2, stored.getRewards().size(),
                "the malformed entry has to survive the copy rather than be dropped");
        assertNotSame(root.getRewards(), stored.getRewards(),
                "and the copy still has to be a copy");
    }

    /**
     * A null entry in a definition's requirements set is dropped rather than propagated, and that is not
     * the same as the null requirement id QuestHudProvider keeps visible by sorting it last: a null entry
     * is no object, so no id and no row could be drawn for it anyway. Either way the claim has to go
     * through, because this runs on the claim path.
     */
    @Test
    void accepts_aQuestWhoseRequirementsHoldANullEntry() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        Set<Requirement> requirements = new HashSet<>();
        requirements.add(requirement);
        requirements.add(null);
        root.setRequirements(requirements);

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a null requirement entry must not stop the quest being given");

        QuestData stored = player.getQuestStore().getQuest("root").orElseThrow();
        assertEquals(Set.of(requirement), stored.getRequirements(),
                "only the real requirement should reach the stored quest, found: "
                        + stored.getRequirements());
    }

    /**
     * A definition whose requirements set is absent entirely. {@code QuestDefinition#requirements} is
     * {@code @NotEmpty} with no initialiser, so validation turns this away at load and a validated
     * config cannot produce it — what this pins is the guard in applyDefinition that reads it as an
     * empty map rather than throwing, which a hand-built definition can still reach.
     */
    @Test
    void accepts_aQuestWhoseRequirementsSetIsAbsent() {
        root.setRequirements(null);

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "an absent requirements set must not stop the quest being given");

        QuestData stored = player.getQuestStore().getQuest("root").orElseThrow();
        assertTrue(stored.getRequirements().isEmpty(),
                "a quest configured with no requirements is stored with none, found: "
                        + stored.getRequirements());
    }

    /**
     * A quest whose parents list arrived null. {@code QuestDefinition#parents} carries no constraint at
     * all, only an {@code emptyList} default, so validation does not turn away a config that sets the
     * key with nothing under it — unlike the requirements set above, which {@code @NotEmpty} catches.
     * Absent means no parents, so there is nothing left to block the claim.
     */
    @Test
    void accepts_aQuestWhoseParentsArrivedAbsent() {
        root.setParents(null);

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "an absent parents list means no parents, so it must not stop the claim");
    }

    @Test
    void rejects_anUnknownBranch() {
        assertEquals(ClaimResult.UNKNOWN_BRANCH, questService.claim(player, "nope", "root"),
                "a branch id that resolves to nothing must be rejected");
    }

    @Test
    void rejects_aNullBranch() {
        assertEquals(ClaimResult.UNKNOWN_BRANCH, questService.claim(player, null, "root"),
                "a null branch id must be rejected rather than dereferenced");
    }

    @Test
    void rejects_aBranchWhoseGateIsNotMet() {
        QuestTestFixture.TestRequirement gate = new QuestTestFixture.TestRequirement();
        gate.setId("gate");
        branch.setRequirements(Set.of(gate));
        incompleteRequirements();

        assertEquals(ClaimResult.BRANCH_LOCKED, questService.claim(player, "main", "root"),
                "a branch gated on an unmet requirement must be locked");
    }

    @Test
    void accepts_aBranchWhoseGateIsMet() {
        // A gate that is present and met, not an absent one. An empty requirement set is also
        // accepted, but only through the isEmpty short-circuit, so asserting on it would pass whether
        // or not that short-circuit exists.
        QuestTestFixture.TestRequirement gate = new QuestTestFixture.TestRequirement();
        gate.setId("gate");
        branch.setRequirements(Set.of(gate));
        completeRequirements();

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a branch whose gate is met is open");
    }

    /**
     * A branch whose requirements arrived null. {@code QuestBranchDefinition#requirements} carries no
     * constraint on the field, only an {@code emptySet} default, so validation lets this through where
     * {@code @NotEmpty} would not. An absent gate means no gate, so the branch is open — and the guard
     * has to return before {@code areRequirementsCompleted}, which streams the same field.
     */
    @Test
    void accepts_aBranchWhoseGateArrivedAbsent() {
        branch.setRequirements(null);

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a branch with no configured gate is open, so the claim must go through");
    }

    @Test
    void locks_theBranchWhenTheGateCannotBeResolved() {
        QuestTestFixture.TestRequirement gate = new QuestTestFixture.TestRequirement();
        gate.setId("gate");
        branch.setRequirements(Set.of(gate));
        requirementService.registerHandler(QuestTestFixture.throwingHandler());

        assertEquals(ClaimResult.BRANCH_LOCKED, questService.claim(player, "main", "root"),
                "an unresolvable gate must lock the branch rather than propagate out of the claim");
    }

    @Test
    void rejects_aQuestThatBelongsToAnotherBranch() {
        QuestDefinition other = new QuestDefinition();
        other.setId("other-only");
        other.setDisplayName("Other");
        QuestBranchDefinition elsewhere = new QuestBranchDefinition();
        elsewhere.setId("side");
        elsewhere.setDisplayName("Side");
        elsewhere.setQuests(List.of(other));

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch, elsewhere));
        questService = new QuestService(requirementService, QuestTestFixture.config(config));

        assertEquals(ClaimResult.NOT_IN_BRANCH, questService.claim(player, "main", "other-only"),
                "a quest id from a different branch must not be claimable through this one");
    }

    @Test
    void rejects_aQuestThePlayerAlreadyHolds() {
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"), "first claim");
        assertEquals(ClaimResult.ALREADY_ACCEPTED, questService.claim(player, "main", "root"),
                "a second claim on the same quest must be rejected");
    }

    @Test
    void rejects_aChildWhoseParentIsAcceptedButUnfinished() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        root.setRequirements(Set.of(requirement));
        incompleteRequirements();

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"), "accept the parent");
        assertEquals(ClaimResult.PARENT_INCOMPLETE, questService.claim(player, "main", "child"),
                "an accepted but unfinished parent must not unlock its child");
    }

    @Test
    void rejects_aChildWhoseParentIdDangles() {
        assertEquals(ClaimResult.PARENT_INCOMPLETE, questService.claim(player, "main", "child"),
                "a parent id that is in nobody's store must read as unsatisfied");
    }

    /**
     * The parent has to be in the store before the child can be claimed: {@code areParentsCompleted}
     * looks the parent up there, so a quest that was never taken is unsatisfied however complete its
     * requirements look in the config.
     */
    @Test
    void accepts_aChildWhoseParentIsComplete() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        root.setRequirements(Set.of(requirement));
        completeRequirements();

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "the parent must itself be claimable first");
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "child"),
                "a completed parent in the store must unlock its child");
    }

    /**
     * The met and unmet halves are separate tests on purpose. RequirementService keeps its handlers
     * in a HashSet and resolves the first match, so a test that registers a second handler for the
     * same pair is really asking which of two equivalent handlers wins an unordered stream: calling
     * completeRequirements and then incompleteRequirements would answer differently from run to run.
     */
    @Test
    void isCompleted_isTrueWhenEveryRequirementIsMet() {
        completeRequirements();

        assertTrue(questService.isCompleted(player, questRequiring("gather-honey")),
                "every requirement met means complete");
    }

    @Test
    void isCompleted_isFalseWhenARequirementIsUnmet() {
        incompleteRequirements();

        assertFalse(questService.isCompleted(player, questRequiring("gather-honey")),
                "an unmet requirement means incomplete");
    }

    /**
     * A requirement with no target is unmet rather than skipped. Skipping it would report a quest as
     * finished, while {@code QuestHudProvider#toRow} reads the same targetless row at progress 0 and
     * keeps it on the HUD — so the unlock rule would disagree with the display of the very same row.
     * Zero is the case worth pinning because it is what a config author types and because it is the
     * one that reaches {@code BigNumber#divide} as a zero divisor.
     */
    @Test
    void isCompleted_isFalseWhenARequirementHasNoTarget() {
        requirementService.registerHandler(QuestTestFixture.handler(BigNumber.ZERO, new BigNumber(10)));

        assertFalse(questService.isCompleted(player, questRequiring("gather-honey")),
                "a requirement with no target cannot be met, so it must not be skipped");
    }

    /**
     * The null half of that guard, where {@code value: 0} is the other half. They differ in whether a
     * config can produce them: {@code BigNumberRequirement#value} is {@code @NotNull}, so validation
     * turns an absent value away at load, while it carries no {@code @Positive}, so a zero target is
     * accepted and reaches the divide. The null case is therefore the defence-in-depth half.
     */
    @Test
    void isCompleted_isFalseWhenARequirementHasANullTarget() {
        requirementService.registerHandler(QuestTestFixture.nullTargetHandler());

        assertFalse(questService.isCompleted(player, questRequiring("gather-honey")),
                "a requirement whose target is absent cannot be met either, and must not be skipped");
    }

    /**
     * A quest whose stored requirement map is empty cannot be finished.
     *
     * <p>The map is empty only when every entry of the configured {@code requirements} set was null and
     * {@code QuestService#applyDefinition} dropped it — {@code QuestDefinition#requirements} is
     * {@code @NotEmpty}, so no legitimately requirement-less quest reaches this. Reading the empty map
     * vacuously as complete reports the quest as done on the very first check and hands the player its
     * whole subtree, which is the unsafe direction: those quests are ones the config never asked them to
     * complete, and the rows showing that are not on the screen.
     *
     * <p>Pinned on {@code QuestData} rather than on a config, because the shape that produces it is a config
     * this suite already covers dropping — {@code accepts_aQuestWhoseRequirementsHoldANullEntry} — and what
     * the map means afterwards is this method's decision alone.
     */
    @Test
    void isCompleted_isFalseWhenEveryRequirementWasDropped() {
        QuestData quest = new QuestData();
        quest.setId("q");

        assertFalse(questService.isCompleted(player, quest),
                "an empty requirement map must not report the quest finished and unlock its subtree");
    }
}
