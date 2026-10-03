package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Scaffolding shared by the quest service suites.
 *
 * <p>The quest code under test reads config, a requirement handler and the player's quest store,
 * and nothing else. None of those three need a running server, which is the whole reason
 * {@link QuestService#claim} returns a result instead of messaging the player itself.
 */
final class QuestTestFixture {

    private QuestTestFixture() {
    }

    /**
     * {@code ConfigSupplier} is not a functional interface — it declares {@code get()} and
     * {@code onReload(Consumer, Consumer)} — so a test fixture cannot be a lambda and has to
     * implement both. Nothing here reloads, so the callback pair is ignored.
     */
    static ConfigSupplier<QuestConfig> config(QuestConfig value) {
        return new ConfigSupplier<QuestConfig>() {
            @Override
            public QuestConfig get() {
                return value;
            }

            @Override
            public void onReload(Consumer<QuestConfig> before, Consumer<QuestConfig> after) {
            }
        };
    }

    /**
     * A requirement type no production handler claims, so the only handler that can resolve it is
     * the one a test registers. {@code Requirement} is abstract and carries nothing but an id.
     */
    static final class TestRequirement extends Requirement {
    }

    /**
     * Answers a fixed completed/target pair, so a test drives requirement progress by choosing
     * numbers rather than by standing up player state.
     *
     * <p>The type arguments are written out rather than inferred: {@code supports} reflects over
     * {@code getGenericInterfaces()} to find them, and an explicit form is what makes that lookup
     * unambiguous.
     */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> handler(BigNumber required,
                                                                               BigNumber completed) {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                return required;
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                return completed;
            }
        };
    }

    /**
     * A handler that reports no target at all, the way a config row that omits
     * {@code BigNumberRequirement#value} does. That field carries {@code @NotNull} with no
     * initialiser and Jakarta validation is enforced nowhere in {@code plugin}, so the omission
     * survives load instead of being rejected, and {@link QuestService#isCompleted} has to read the
     * absent target as unmet rather than dereference it.
     */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> nullTargetHandler() {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                return null;
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                return new BigNumber(10);
            }
        };
    }

    /**
     * A handler that fails the way a mis-typed gate does. {@code RequirementService#findHandler}
     * throws {@code IllegalStateException} for an unresolvable pair, and
     * {@link QuestService#isBranchAvailable} has to turn that into a locked branch rather than let
     * it escape.
     */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> throwingHandler() {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                throw new IllegalStateException("no handler for this context");
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                throw new IllegalStateException("no handler for this context");
            }
        };
    }

    /**
     * The three abstract members are never read by the code under test, but
     * {@code SimulatorPlayer}'s constructor calls two of them, so they have to answer something.
     * {@code null} is safe: the quest paths touch {@code getQuestStore()} and nothing else on the
     * player, and {@code getPlayer()} — the one member that reaches for Bukkit — is never called.
     */
    static final class TestPlayer extends SimulatorPlayer {

        TestPlayer(UUID id) {
            super(id);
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
