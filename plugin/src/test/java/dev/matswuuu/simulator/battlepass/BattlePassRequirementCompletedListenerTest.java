package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Drives the chain a battle pass quest completion travels — a requirement listener credits the quest's
 * requirement, the bracket notices the crossing, the completed listener is called and the xp lands on
 * the player's store.
 *
 * <p>Driven through a real {@code RequirementService} rather than by calling
 * {@code onRequirementCompleted} directly, for the reason the quest suite gives: what makes a quest pay
 * once is the "was already complete" read in {@code AbstractRequirementListener#credit}, and that guard
 * is only in play when the credit actually travels through the bracket.
 */
class BattlePassRequirementCompletedListenerTest {

    private static final String CATEGORY_ID = "daily";
    private static final String CATEGORY_DISPLAY_NAME = "Ежедневные задания";
    private static final String REQUIREMENT_ID = "kill-zombies";
    private static final String COUNT_KEY = "count";
    private static final BigNumber REQUIRED = new BigNumber(3);

    private TestPlayer player;
    private BattlePassQuest quest;
    private BattlePassQuestCategory category;

    @BeforeEach
    void setUp() {
        // NotificationService is a static singleton reached statically by the listener, so constructing it
        // is what makes the call reachable without a Bukkit player. Its message service is null on purpose:
        // TestPlayer#getPlayer answers null, which is the branch that queues the notification instead of
        // sending it through a channel. The text is not asserted, because the service offers no way to
        // read a queued notification back.
        new NotificationService(null);

        player = new TestPlayer(UUID.randomUUID());

        TestRequirement requirement = new TestRequirement();
        requirement.setId(REQUIREMENT_ID);

        quest = new BattlePassQuest();
        quest.setRequirement(requirement);

        category = new BattlePassQuestCategory();
        category.setId(CATEGORY_ID);
        category.setDisplayName(CATEGORY_DISPLAY_NAME);
        category.setUpdateInterval(Duration.ofSeconds(-1));
        category.setQuests(List.of(quest));
    }

    /**
     * A quest still short of its target must not pay: the completed listener is only ever reached on the
     * credit that crosses, so nothing here has paid and nothing should have.
     */
    @Test
    void paysNothingUntilTheRequirementIsSatisfied() {
        CreditListener listener = wire(10, 100, 100);

        credit(listener, 2);

        assertEquals(0, player.getBattlePassStore().getXp(),
                "a quest still short of its target must not pay out");
        assertEquals(1, player.getBattlePassStore().getLevel(),
                "an unpaid quest must not have moved the player up a level");
    }

    @Test
    void paysTheQuestsXpRewardOnTheCreditThatFinishesIt() {
        CreditListener listener = wire(10, 100, 100);

        credit(listener, 3);

        assertEquals(10, player.getBattlePassStore().getXp(),
                "the credit that finished the requirement must pay the quest's xp reward");
    }

    /**
     * The whole reason the bracket reads completion before the credit. Without it these later credits
     * would cross again and pay a second time, because nothing else records that the quest was already
     * settled.
     */
    @Test
    void paysOnlyOnceForARequirementThatKeepsEarningProgress() {
        CreditListener listener = wire(10, 100, 100);

        credit(listener, 5);

        assertEquals(10, player.getBattlePassStore().getXp(),
                "a requirement credited past its target must not pay the quest again");
    }

    /**
     * The balance carried into the new level is drawn against <em>that</em> level's own target, so only
     * what is left above the one just paid for survives.
     */
    @Test
    void carriesTheLeftoverIntoTheNextLevel() {
        CreditListener listener = wire(10, 6, 100, 100);

        credit(listener, 3);

        assertEquals(2, player.getBattlePassStore().getLevel(),
                "an xp reward above the first level's target must roll the level forward");
        assertEquals(4, player.getBattlePassStore().getXp(),
                "only the balance above the target paid is carried into the new level");
    }

    @Test
    void rollsThroughEveryLevelTheRewardCanPayFor() {
        CreditListener listener = wire(10, 3, 3, 100, 100);

        credit(listener, 3);

        assertEquals(3, player.getBattlePassStore().getLevel(),
                "a reward covering two level targets must land on the first one it cannot pay in full");
        assertEquals(4, player.getBattlePassStore().getXp(),
                "the balance left after the second target is what carries");
    }

    /**
     * There is no further level for a balance to be drawn against, so none is kept — and none may be,
     * because a reload that appended a level would turn that stored balance into progress the player
     * never earned.
     */
    @Test
    void aBalancePastTheLastLevelIsNotBanked() {
        CreditListener listener = wire(250, 100, 100, 100);

        credit(listener, 3);

        assertEquals(3, player.getBattlePassStore().getLevel(),
                "a reward covering every target must leave the player on the last level");
        assertEquals(0, player.getBattlePassStore().getXp(),
                "nothing may be banked once the last level has been paid for");
    }

    /**
     * Wires the production chain — handler, requirement listener, battle pass delegate, completed
     * listener — against one quest paying {@code xpReward} across a pass whose levels require
     * {@code requiredXp} each.
     */
    private CreditListener wire(int xpReward, int... requiredXp) {
        quest.setXpReward(xpReward);

        BattlePassConfig config = new BattlePassConfig();
        config.setLevels(Arrays.stream(requiredXp)
                .mapToObj(BattlePassRequirementCompletedListenerTest::level)
                .toList());

        RequirementService requirementService = new RequirementService();
        requirementService.registerHandler(new StoredProgressHandler());
        requirementService.registerCompletedListener(new BattlePassRequirementCompletedListener(config(config)));

        CreditListener listener = new CreditListener(requirementService);
        listener.addDelegate(new BattlePassRequirementDelegateListener());
        requirementService.registerListener(listener);
        return listener;
    }

    /** Credits {@code times} times, one kill each, against the quest under test. */
    private void credit(CreditListener listener, int times) {
        for (int i = 0; i < times; i++) {
            listener.onCompleted(
                    new BattlePassRequirementContext(player, category, quest),
                    TestRequirement.class,
                    new RequirementListener.Context(Map.of(COUNT_KEY, new BigNumber(1))));
        }
    }

    private static BattlePassLevel level(int requiredXp) {
        BattlePassLevel level = new BattlePassLevel();
        level.setRequiredXp(requiredXp);
        return level;
    }

    /**
     * {@code ConfigSupplier} is not a functional interface — it declares {@code get()} and
     * {@code onReload(Consumer, Consumer)} — so a test cannot hand one in as a lambda. Nothing reloads
     * here, so the callback pair is ignored.
     */
    private ConfigSupplier<BattlePassConfig> config(BattlePassConfig value) {
        return new ConfigSupplier<BattlePassConfig>() {
            @Override
            public BattlePassConfig get() {
                return value;
            }

            @Override
            public void onReload(@NotNull Consumer<BattlePassConfig> before,
                                 @NotNull Consumer<BattlePassConfig> after) {
            }
        };
    }

    /**
     * Answers progress from the store the delegate writes into, rather than from a captured number, so
     * the bracket sees each credit land. A handler answering a constant would make both of its reads
     * agree with each other and hide a bracket that never looked again.
     *
     * <p>The type arguments are written out rather than inferred: {@code supports} reflects over
     * {@code getGenericInterfaces()} to find them, and an explicit form is what makes that lookup
     * unambiguous.
     */
    private static final class StoredProgressHandler
            implements RequirementHandler<BattlePassRequirementContext, TestRequirement> {

        @Override
        public BigNumber getRequired(TestRequirement requirement) {
            return REQUIRED;
        }

        @Override
        public BigNumber getCompleted(BattlePassRequirementContext context, TestRequirement requirement) {
            return context.getSimulatorPlayer()
                    .getBattlePassStore()
                    .getProgress(context.getCategory().getId(), requirement.getId());
        }

    }

    private static final class CreditListener extends AbstractRequirementListener<BattlePassRequirementContext> {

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

    /**
     * A requirement type no production handler claims, so the only handler that can resolve it is the
     * one this suite registers. {@code Requirement} is abstract and carries nothing but an id.
     */
    private static final class TestRequirement extends Requirement {
    }

    /**
     * {@code null} rather than the inherited {@code Bukkit.getPlayer(id)}, which needs a running server.
     * It is what makes the notification take its queueing branch instead of reaching the message channel.
     * The other three abstract members are never read here either, but {@code SimulatorPlayer}'s
     * constructor calls two of them, so they have to answer something.
     *
     * <p>Nested rather than a separate top-level fixture on purpose: JUnit discovers every class in the
     * test output and reflects over a candidate's whole method list, so a {@code SimulatorPlayer}
     * subclass of its own would need a test exclusion — see the note on {@code QuestTestFixture} in
     * {@code plugin/build.gradle.kts}. A nested class is not a candidate, and no test method here
     * declares a Bukkit-typed member.
     */
    private static final class TestPlayer extends SimulatorPlayer {

        TestPlayer(UUID id) {
            super(id);
        }

        @Override
        public Player getPlayer() {
            return null;
        }

        @Override
        public SimulatorPlayerInventory createInventory() {
            return null;
        }

        @Override
        public SimulatorPlayerSettings createSettings() {
            return null;
        }

        @Override
        public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
            return null;
        }

    }

}
