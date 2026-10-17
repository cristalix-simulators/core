package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.message.deserializer.MessageDeserializer;
import dev.matswuuu.message.serializer.MessageSerializer;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import io.netty.buffer.ByteBuf;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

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
        return handler(required, () -> completed);
    }

    /** A handler that re-reads its completed side on every call, so a test can move progress in place. */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> handler(BigNumber required,
                                                                               Supplier<BigNumber> completed) {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                return required;
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                return completed.get();
            }
        };
    }

    /**
     * A handler that reports no target at all. {@code BigNumberRequirement#value} is
     * {@code @NotNull}, so validation turns an absent target away at load and a validated config
     * cannot produce this; the handler exists so the guard in {@link QuestService#isCompleted} that
     * reads an absent target as unmet is pinned rather than merely asserted.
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
     * A handler that cannot tolerate a null requirement entry.
     *
     * <p>{@code GenericUtils#match} skips a null argument, so a null entry in a config's
     * {@code requirements} set is handed to <em>every</em> registered handler as if it matched, and the
     * handler then dereferences it the way a real one does — {@code BigNumberRequirementHandler} reads
     * {@code requirement.getValue()}. {@link #handler} cannot reproduce that, because it answers from a
     * captured number and never touches the requirement, so the null would pass through unnoticed.
     */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> nullEntryHandler() {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                return requirement.getId() == null ? null : new BigNumber(10);
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                return requirement.getId() == null ? null : new BigNumber(10);
            }
        };
    }

    /**
     * The three abstract members are never read by the code under test, but
     * {@code SimulatorPlayer}'s constructor calls two of them, so they have to answer something.
     * {@code null} is safe: the quest paths touch {@code getQuestStore()} and nothing else on the
     * player, and {@code getPlayer()} is answered below.
     */
    static final class TestPlayer extends SimulatorPlayer {

        TestPlayer(UUID id) {
            super(id);
        }

        /**
         * {@code null} rather than the inherited {@code Bukkit.getPlayer(id)}, which needs a running
         * server. The menu push is the one quest path that reads it, so it is answered here rather
         * than the menu being exercised some other way.
         *
         * <p>Overriding it does not make the build's {@code QuestTestFixture*} test exclusion
         * redundant: JUnit discovery reflects over a candidate's whole method list, and the override
         * still declares {@code org.bukkit.entity.Player} as its return type.
         */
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

    /**
     * Keeps the last payload it was handed, so a test can read what a menu push produced.
     *
     * <p>The player argument is ignored: {@link TestPlayer#getPlayer()} answers {@code null}, and no
     * test here can stand up a Bukkit server. Every other member of {@code MessageService} is left
     * inert rather than throwing, because none of them is on the path under test and a fake that threw
     * would only report a failure the production code never had a chance to cause.
     */
    static final class RecordingMessageService implements MessageService {

        private Object payload;

        Object payload() {
            return payload;
        }

        @Override
        public void send(Player player, String channel, Object value) {
            payload = value;
        }

        @Override
        public void setDefaultSerializer(@NotNull Class<? extends MessageSerializer> serializerClass) {
        }

        @Override
        public void setDefaultDeserializer(@NotNull Class<? extends MessageDeserializer> deserializerClass) {
        }

        @Override
        public void send(@NotNull Player player, @NotNull String channel, @Nullable Object value,
                         @NotNull Class<? extends MessageSerializer> targetSerializer) {
            send(player, channel, value);
        }

        @Override
        public void send(@NotNull Iterable<? extends Player> players, @NotNull String channel,
                         @Nullable Object value) {
            payload = value;
        }

        @Override
        public void send(@NotNull Iterable<? extends Player> players, @NotNull String channel,
                         @Nullable Object value,
                         @NotNull Class<? extends MessageSerializer> targetSerializer) {
            send(players, channel, value);
        }

        @Override
        public void batch(@NotNull Player player, @NotNull Runnable callback) {
            callback.run();
        }

        @Override
        public <T> T parseMessage(@NotNull ByteBuf buffer,
                                  @NotNull Class<T> type) {
            return null;
        }

        @Override
        public <T> T parseMessage(@NotNull ByteBuf buffer,
                                  @NotNull Class<? extends MessageDeserializer> targetSerializer,
                                  @NotNull Class<T> type) {
            return null;
        }

        @Override
        public <T> void registerListener(@NotNull PayloadListener<T> listener) {
        }

        @Override
        public <T> void unregisterListener(@NotNull PayloadListener<T> listener) {
        }

        @Override
        public void unregisterAllListeners() {
        }
    }
}
