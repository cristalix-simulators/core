package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives the whole chain a quest completion travels — a requirement listener credits the quest, the
 * bracket notices the crossing, the completed listener is called, the quest is re-read for
 * completion and the reward is applied.
 *
 * <p>Driven through a real {@code RequirementService} rather than by calling
 * {@code onRequirementCompleted} directly, because the guarantee under test is not the completed
 * listener's own: called twice for one quest it pays twice. What makes a quest pay once is the
 * "was already complete" read in {@code AbstractRequirementListener#credit}, and that guard is only
 * in play when the credit actually travels through the bracket. A direct call would bypass it, and
 * the test would be asserting a property the production path does not have.
 */
class QuestRequirementCompletedListenerTest {

    private static final String QUEST_ID = "honey-1";
    private static final String BRANCH_ID = "bees";
    private static final String REQUIREMENT_ID = "gather-honey";
    private static final String REWARD_ID = "honey-jar";
    private static final String SECOND_REQUIREMENT_ID = "hive-frames";
    private static final BigNumber REQUIRED = new BigNumber(3);
    private static final BigNumber SECOND_REQUIRED = new BigNumber(5);
    private static final String COUNT_KEY = "count";

    private final List<String> grantedRewardIds = new ArrayList<>();
    /** Per-requirement target, so one quest can hold a step that completes long before another. */
    private final Map<String, BigNumber> targets = new HashMap<>();

    private QuestTestFixture.TestPlayer player;
    private QuestData quest;
    private CreditListener creditListener;

    @BeforeEach
    void setUp() {
        // NotificationService is a static singleton reached statically by the listener. Constructing it
        // is what makes that reachable without a Bukkit player: TestPlayer#getPlayer answers null, so
        // the notification is queued inside the service rather than sent through the message channel.
        // Its text is therefore not asserted here — the service offers no way to read a queued one back.
        new NotificationService(new QuestTestFixture.RecordingMessageService());

        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());

        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(REQUIREMENT_ID);
        targets.put(REQUIREMENT_ID, REQUIRED);

        QuestTestFixture.TestRequirement second = new QuestTestFixture.TestRequirement();
        second.setId(SECOND_REQUIREMENT_ID);
        targets.put(SECOND_REQUIREMENT_ID, SECOND_REQUIRED);

        TestReward reward = new TestReward();
        reward.setId(REWARD_ID);

        quest = new QuestData();
        quest.setId(QUEST_ID);
        quest.setRequirements(new HashMap<>(Map.of(
                REQUIREMENT_ID, requirement,
                SECOND_REQUIREMENT_ID, second)));
        quest.setRewards(List.of(reward));
        player.getQuestStore().getQuests().put(QUEST_ID, quest);

        creditListener = chain(configWithTheQuest());
    }

    /**
     * Wires the production chain — handler, requirement listener, quest delegate, completed listener
     * — against one quest config. Each call builds its own service so a test can supply a different
     * config without the previous registration still listening.
     */
    private CreditListener chain(QuestConfig config) {
        RequirementService requirementService = new RequirementService();
        // Progress is answered from the quest's own store rather than a captured number, so the bracket
        // sees each credit land. A handler answering a constant would make both of its reads agree
        // with each other and hide a bracket that never looked again.
        requirementService.registerHandler(new StoredProgressHandler(targets));

        RewardService rewardService = new RewardService();
        rewardService.registerHandler(new RewardHandler<SimulatorPlayer, TestReward>() {
            @Override
            public void reward(SimulatorPlayer target, TestReward reward) {
                grantedRewardIds.add(reward.getId());
            }
        });

        requirementService.registerCompletedListener(new QuestRequirementCompletedListener(
                new QuestService(requirementService, QuestTestFixture.config(config)), rewardService));

        CreditListener listener = new CreditListener(requirementService);
        listener.addDelegate(new QuestRequirementDelegateListener());
        requirementService.registerListener(listener);
        return listener;
    }

    private QuestConfig configWithTheQuest() {
        QuestDefinition definition = new QuestDefinition();
        definition.setId(QUEST_ID);
        definition.setDisplayName("Медовый сбор");

        QuestBranchDefinition branch = new QuestBranchDefinition();
        branch.setId(BRANCH_ID);
        branch.setDisplayName("Пчёлы");
        branch.setQuests(List.of(definition));

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch));
        return config;
    }

    private void credit(CreditListener listener, String requirementId) {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(requirementId);
        listener.onCompleted(
                new QuestRequirementContext(player, quest),
                QuestTestFixture.TestRequirement.class,
                new RequirementListener.Context(Map.of(COUNT_KEY, new BigNumber(1))));
    }

    private void credit(String requirementId) {
        credit(creditListener, requirementId);
    }

    private void credit(String requirementId, int times) {
        credit(creditListener, requirementId, times);
    }

    private void credit(CreditListener listener, String requirementId, int times) {
        for (int i = 0; i < times; i++) {
            credit(listener, requirementId);
        }
    }

    /**
     * The step this test finishes is not the quest. Its own requirement crosses on the third credit,
     * so the completed listener does run — and has to hold off, because the second step is untouched.
     * A listener that paid on the crossing alone would hand out the reward three credits early.
     */
    @Test
    void paysNothingWhileAnotherStepOfTheSameQuestIsOutstanding() {
        credit(REQUIREMENT_ID, 3);

        assertTrue(grantedRewardIds.isEmpty(),
                "a quest with an unfinished step must not pay out, granted: " + grantedRewardIds);
    }

    @Test
    void paysNothingUntilTheLastRequirementIsSatisfied() {
        credit(REQUIREMENT_ID, 2);

        assertTrue(grantedRewardIds.isEmpty(),
                "a quest still short of its target must not pay out, granted: " + grantedRewardIds);
    }

    /** The credit that finishes the <em>quest</em> pays it — here the second step's last credit. */
    @Test
    void paysOutWhenEveryStepIsSatisfied() {
        credit(REQUIREMENT_ID, 3);
        credit(SECOND_REQUIREMENT_ID, 5);

        assertEquals(List.of(REWARD_ID), grantedRewardIds,
                "the credit that finished the last step must pay the quest exactly once");
    }

    /**
     * The whole reason the bracket reads completion before the credit. Without it these later credits
     * would cross again and pay a second time, because nothing else records that the quest was
     * already settled.
     */
    @Test
    void paysOutOnlyOnceForAQuestThatKeepsEarningProgress() {
        credit(REQUIREMENT_ID, 3);
        credit(SECOND_REQUIREMENT_ID, 5);
        credit(REQUIREMENT_ID, 2);

        assertEquals(List.of(REWARD_ID), grantedRewardIds,
                "a requirement credited past its target must not pay the quest again");
    }

    /**
     * The payout reads the reward list off the held {@link QuestData}, not off the config. An empty
     * config stands in for one whose reward row was removed on reload: an already-accepted quest
     * still pays what it was promised, and the missing display name falls back to the quest id
     * instead of stopping the payout.
     */
    @Test
    void paysTheRewardRecordedOnTheHeldQuestWhenTheConfigNoLongerHasTheQuest() {
        CreditListener listener = chain(new QuestConfig());

        credit(listener, REQUIREMENT_ID, 3);
        credit(listener, SECOND_REQUIREMENT_ID, 5);

        assertEquals(List.of(REWARD_ID), grantedRewardIds,
                "the held reward must be applied even with no config definition to read it from");
    }

    private static final class TestReward extends Reward {

        @Override
        public boolean isAncestorTo(Reward reward) {
            return false;
        }

        @Override
        public boolean isOneTime() {
            return true;
        }

    }

    private static final class StoredProgressHandler
            implements RequirementHandler<QuestRequirementContext, QuestTestFixture.TestRequirement> {

        private final Map<String, BigNumber> targets;

        StoredProgressHandler(Map<String, BigNumber> targets) {
            this.targets = targets;
        }

        @Override
        public BigNumber getRequired(QuestTestFixture.TestRequirement requirement) {
            return targets.getOrDefault(requirement.getId(), REQUIRED);
        }

        @Override
        public BigNumber getCompleted(QuestRequirementContext context,
                                      QuestTestFixture.TestRequirement requirement) {
            return context.getQuest().getRequirementsProgress()
                    .getOrDefault(requirement.getId(), BigNumber.ZERO);
        }

    }

    private static final class CreditListener extends AbstractRequirementListener<RequirementContext> {

        CreditListener(RequirementService requirementService) {
            super(requirementService);
        }

        @Override
        protected boolean supports(Requirement requirement, Context context) {
            return true;
        }

        @Override
        protected BigNumber getCount(Context context) {
            return context.getData(COUNT_KEY);
        }

    }

}