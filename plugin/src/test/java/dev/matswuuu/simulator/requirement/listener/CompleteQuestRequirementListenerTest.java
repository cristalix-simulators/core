package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins which quest completions a {@link CompleteQuestRequirement} counts, and how much each one is
 * worth.
 *
 * <p>The requirement has two independent ways of naming what it wants — one quest, or a branch whose
 * quests it counts — and the payload names both, so every test states which pair it completes. A
 * listener that checked only one field would satisfy the tests that pin one at a time and quietly
 * credit a quest the config did not ask for, which is why {@link #bothPinnedFields_mustAgree} and
 * {@link #anUnpinnedRequirement_countsAnyQuest} sit next to each other.
 */
class CompleteQuestRequirementListenerTest {

    private static final String BRANCH_ID = "bees";
    private static final String QUEST_ID = "honey-1";
    private static final String OTHER_BRANCH_ID = "wasps";
    private static final String OTHER_QUEST_ID = "sting-1";
    private static final String REQUIREMENT_ID = "finish-honey-1";

    /**
     * The progress the delegate writes and the handler reads, so the completion bracket sees each
     * credit land rather than a constant that never moves.
     */
    private final Map<String, BigNumber> progress = new HashMap<>();

    private RequirementService requirementService;
    private CompleteQuestRequirementListener listener;
    private RequirementContext context;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        requirementService.registerHandler(new StoredProgressHandler(progress));
        listener = new CompleteQuestRequirementListener(requirementService);
        requirementService.registerListener(listener);
        // Nothing on this path calls getSimulatorPlayer(), so no player has to be stood up. The
        // production contexts are QuestRequirementContext, GuideRequirementContext and
        // BattlePassRequirementContext, and the listener is declared for RequirementContext so that
        // one parameter covers all three.
        context = new PlayerRequirementContext(null);
    }

    @Test
    void creditsTheRequirementPinnedToTheCompletedQuest() {
        offer(pinnedTo(QUEST_ID));

        completeQuest(BRANCH_ID, QUEST_ID);

        assertEquals(1.0, completedOf(REQUIREMENT_ID), 1e-9,
                "a requirement naming that quest must count the completion");
    }

    @Test
    void ignoresARequirementPinnedToAnotherQuest() {
        offer(pinnedTo(OTHER_QUEST_ID));

        completeQuest(BRANCH_ID, QUEST_ID);

        assertEquals(0.0, completedOf(REQUIREMENT_ID), 1e-9,
                "a requirement naming another quest must not count this one");
    }

    @Test
    void creditsABranchScopedRequirementForAQuestOfThatBranch() {
        offer(pinnedToBranch(BRANCH_ID));

        completeQuest(BRANCH_ID, OTHER_QUEST_ID);

        assertEquals(1.0, completedOf(REQUIREMENT_ID), 1e-9,
                "a branch-scoped requirement counts any quest of the branch, not the one it names");
    }

    @Test
    void ignoresABranchScopedRequirementForAQuestOfAnotherBranch() {
        offer(pinnedToBranch(OTHER_BRANCH_ID));

        completeQuest(BRANCH_ID, QUEST_ID);

        assertEquals(0.0, completedOf(REQUIREMENT_ID), 1e-9,
                "a requirement scoped to another branch must not count this quest");
    }

    /**
     * Neither field pinned is what a config asking for "any quest" writes. Both fields set is a
     * config asking for one quest <em>and</em> pinning the branch it is looked up in, so the two
     * have to agree rather than either one winning.
     */
    @Test
    void anUnpinnedRequirement_countsAnyQuest() {
        offer(pinnedTo(null, null));

        completeQuest(OTHER_BRANCH_ID, OTHER_QUEST_ID);

        assertEquals(1.0, completedOf(REQUIREMENT_ID), 1e-9,
                "a requirement naming neither must count every completed quest");
    }

    @Test
    void creditsARequirementPinnedToThatQuestAndBranch() {
        offer(pinnedTo(QUEST_ID, BRANCH_ID));

        completeQuest(BRANCH_ID, QUEST_ID);

        assertEquals(1.0, completedOf(REQUIREMENT_ID), 1e-9,
                "both pinned fields agreeing is the match");
    }

    @Test
    void bothPinnedFields_mustAgree() {
        offer(pinnedTo(QUEST_ID, OTHER_BRANCH_ID));

        completeQuest(BRANCH_ID, QUEST_ID);

        assertEquals(0.0, completedOf(REQUIREMENT_ID), 1e-9,
                "the quest id matching must not carry a requirement pinned to another branch");
    }

    /** The quantity on the requirement is the target, so each completion is worth one. */
    @Test
    void accumulatesOnePerCompletedQuest() {
        offer(pinnedTo(null, null, 3));

        completeQuest(BRANCH_ID, QUEST_ID);
        completeQuest(BRANCH_ID, OTHER_QUEST_ID);

        assertEquals(2.0, completedOf(REQUIREMENT_ID), 1e-9,
                "each completed quest must add one to the requirement's progress");
    }

    /**
     * The count is read off the payload rather than assumed, so a publisher that settles several
     * quests in one step can credit them all at once — the shape {@code ShopService} already uses
     * for a purchase quantity.
     */
    @Test
    void creditsTheQuantityThePayloadPublishes() {
        offer(pinnedTo(null, null, 5));

        requirementService.callListeners(context, CompleteQuestRequirement.class,
                completion(BRANCH_ID, QUEST_ID, new BigNumber(3)));

        assertEquals(3.0, completedOf(REQUIREMENT_ID), 1e-9,
                "the published count must be credited, not a hardcoded one");
    }

    /**
     * A payload with no count credits nothing, because {@code onCompleted} reads the count before it
     * resolves a delegate. The publisher always sends one, so this only pins that a caller who
     * forgets cannot advance a requirement by accident.
     */
    @Test
    void aPayloadWithoutACount_creditsNothing() {
        offer(pinnedTo(null, null));

        requirementService.callListeners(context, CompleteQuestRequirement.class,
                new RequirementListener.Context(Map.of(
                        CompleteQuestRequirement.BRANCH_ID, BRANCH_ID,
                        CompleteQuestRequirement.QUEST_ID, QUEST_ID)));

        assertEquals(0.0, completedOf(REQUIREMENT_ID), 1e-9,
                "no published count must mean no credit, found: " + progress);
    }

    /**
     * {@code Requirement} is abstract and carries nothing but an id, so a subclass stands in for a
     * config row of some other type. The service hands every supporting listener the requirement it
     * was asked about, so this is reachable without anyone asking for it deliberately.
     */
    @Test
    void aRequirementOfAnotherType_isNotCredited() {
        Requirement other = new OtherRequirement();
        other.setId(REQUIREMENT_ID);
        offer(other);

        requirementService.callListeners(context, OtherRequirement.class,
                completion(BRANCH_ID, QUEST_ID, new BigNumber(1)));

        assertEquals(0.0, completedOf(REQUIREMENT_ID), 1e-9,
                "a requirement that is not a quest completion must not be credited, found: " + progress);
    }

    /**
     * The delegate is added here rather than in {@code setUp}: {@code onCompleted} resolves the
     * delegate with a {@code findFirst} over a {@code HashSet}, so a second one offering nothing
     * would win the race some tests and lose it others.
     */
    private void offer(Requirement... requirements) {
        listener.addDelegate(new ProgressDelegate(progress, List.of(requirements)));
    }

    private void completeQuest(String branchId, String questId) {
        requirementService.callListeners(context, CompleteQuestRequirement.class,
                completion(branchId, questId, new BigNumber(1)));
    }

    /**
     * The payload the production publisher builds: which branch the finished quest belongs to, which
     * quest it was, and how many quests that step settled.
     */
    private RequirementListener.Context completion(String branchId, String questId, BigNumber count) {
        return new RequirementListener.Context(Map.of(
                CompleteQuestRequirement.BRANCH_ID, branchId,
                CompleteQuestRequirement.QUEST_ID, questId,
                CompleteQuestRequirement.QUANTITY, count));
    }

    private CompleteQuestRequirement pinnedTo(String questId) {
        return pinnedTo(questId, null, 1);
    }

    private CompleteQuestRequirement pinnedToBranch(String branchId) {
        return pinnedTo(null, branchId, 1);
    }

    private CompleteQuestRequirement pinnedTo(String questId, String branchId) {
        return pinnedTo(questId, branchId, 1);
    }

    private CompleteQuestRequirement pinnedTo(String questId, String branchId, int quantity) {
        CompleteQuestRequirement requirement = new CompleteQuestRequirement();
        requirement.setId(REQUIREMENT_ID);
        requirement.setQuestId(questId);
        requirement.setBranchId(branchId);
        requirement.setQuantity(quantity);
        return requirement;
    }

    private double completedOf(String requirementId) {
        return progress.getOrDefault(requirementId, BigNumber.ZERO).toDouble();
    }

    private static final class OtherRequirement extends Requirement {
    }

    /**
     * Answers the same target the production handler does, so a requirement pinned to no quest and
     * one asking for three behave the way a quest's own progress read would see them.
     */
    private static final class StoredProgressHandler
            implements RequirementHandler<PlayerRequirementContext, CompleteQuestRequirement> {

        private final Map<String, BigNumber> progress;

        StoredProgressHandler(Map<String, BigNumber> progress) {
            this.progress = progress;
        }

        @Override
        public BigNumber getRequired(CompleteQuestRequirement requirement) {
            return new BigNumber(Math.max(1, requirement.getQuantity()));
        }

        @Override
        public BigNumber getCompleted(PlayerRequirementContext context,
                                       CompleteQuestRequirement requirement) {
            return progress.getOrDefault(requirement.getId(), BigNumber.ZERO);
        }

    }

    private static final class ProgressDelegate
            implements AbstractRequirementListener.Delegate<PlayerRequirementContext> {

        private final Map<String, BigNumber> progress;
        private final Collection<Requirement> requirements;

        ProgressDelegate(Map<String, BigNumber> progress, Collection<Requirement> requirements) {
            this.progress = progress;
            this.requirements = requirements;
        }

        @Override
        public Collection<Requirement> getRequirements(PlayerRequirementContext context) {
            return requirements;
        }

        @Override
        public void addProgress(PlayerRequirementContext context,
                                Requirement requirement,
                                BigNumber count) {
            progress.merge(requirement.getId(), count, BigNumber::add);
        }

    }

}