package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.ResourceRequirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Drives {@link QuestHudProvider#snapshot} end to end, where the rest of the quest HUD tests exercise its
 * package-private pieces.
 *
 * <p>What is pinned here is {@code snapshot}'s own loop over the config, which no amount of testing
 * {@code select} or {@code toRow} can reach. The doubles are hand-rolled rather than mocked, matching the
 * other {@code plugin} tests: this repo has no mocking library and this change does not add one.
 *
 * <p>{@link TestPlayer}'s three abstract methods are never reached — {@code snapshot} reads only
 * {@code getQuestStore()} off the player, and the base constructor's stores are plain in-memory maps.
 * {@link FixedConfigSupplier} exists only because {@code ConfigSupplier} declares two abstract methods, so
 * it is not a functional interface and cannot be a lambda. {@code RewardService} is left null because
 * {@code snapshot} never touches it — only {@code QuestMenu.open} does.
 */
class QuestHudProviderSnapshotTest {

    /** Half of a requirement: enough to keep the quest on the HUD, since progress below 1 means incomplete. */
    private static final class HalfDoneHandler implements RequirementHandler<QuestRequirementContext, ResourceRequirement> {

        @Override
        public BigNumber getRequired(ResourceRequirement requirement) {
            return new BigNumber(10);
        }

        @Override
        public BigNumber getCompleted(QuestRequirementContext context, ResourceRequirement requirement) {
            return new BigNumber(5);
        }
    }

    private static final class TestPlayer extends SimulatorPlayer {

        TestPlayer() {
            super(UUID.randomUUID());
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

    private record FixedConfigSupplier(QuestConfig config) implements ConfigSupplier<QuestConfig> {

        @Override
        public QuestConfig get() {
            return config;
        }

        @Override
        public void onReload(Consumer<QuestConfig> before, Consumer<QuestConfig> after) {
        }
    }

    private static ResourceRequirement requirement(String id) {
        ResourceRequirement requirement = new ResourceRequirement();
        requirement.setId(id);
        requirement.setResourceName("honey");
        requirement.setValue(new BigNumber(10));
        return requirement;
    }

    private static QuestDefinition quest(String id, String displayName, Requirement... requirements) {
        QuestDefinition definition = new QuestDefinition();
        definition.setId(id);
        definition.setDisplayName(displayName);
        definition.setRequirements(new LinkedHashSet<>(List.of(requirements)));
        // QuestDefinition#rewards is @NotEmpty but declarative only, and snapshot never reads it.
        definition.setRewards(emptyList());
        return definition;
    }

    private static QuestBranchDefinition branch(String id, QuestDefinition... quests) {
        QuestBranchDefinition definition = new QuestBranchDefinition();
        definition.setId(id);
        definition.setDisplayName(id);
        definition.setQuests(List.of(quests));
        return definition;
    }

    private static QuestHudProvider provider(QuestBranchDefinition... branches) {
        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branches));
        RequirementService requirementService = new RequirementService();
        requirementService.registerHandler(new HalfDoneHandler());
        return new QuestHudProvider(
                new QuestService(requirementService, null, new FixedConfigSupplier(config)),
                requirementService);
    }

    private static List<String> ids(List<QuestHudPayload.Quest> quests) {
        return quests.stream().map(QuestHudPayload.Quest::getId).toList();
    }

    @Test
    void aQuestIdDeclaredInTwoBranches_isEmittedOnce() {
        // Nothing enforces uniqueness across branches, and QuestMenu.open already collapses a duplicate
        // with (first, _) -> first. Without the same collapse the HUD payload would carry the quest twice
        // and the client would draw two cards for it.
        QuestHudProvider provider = provider(
                branch("first", quest("hunter", "Hunter", requirement("bees"))),
                branch("second", quest("hunter", "Hunter again", requirement("hives"))));

        List<QuestHudPayload.Quest> quests = provider.snapshot(new TestPlayer()).getQuests();

        assertEquals(List.of("hunter"), ids(quests));
    }

    @Test
    void aQuestIdDeclaredTwiceWithinOneBranch_isEmittedOnce() {
        QuestHudProvider provider = provider(
                branch("only", quest("hunter", "Hunter", requirement("bees")),
                        quest("hunter", "Hunter again", requirement("hives"))));

        assertEquals(List.of("hunter"), ids(provider.snapshot(new TestPlayer()).getQuests()));
    }

    @Test
    void distinctQuestIds_keepEveryOneOfThem() {
        // The guard must not collapse two genuinely different quests into one.
        QuestHudProvider provider = provider(
                branch("first", quest("hunter", "Hunter", requirement("bees"))),
                branch("second", quest("beekeeper", "Beekeeper", requirement("hives"))));

        assertEquals(List.of("hunter", "beekeeper"), ids(provider.snapshot(new TestPlayer()).getQuests()));
    }

    @Test
    void snapshot_resolvesEachRequirementsProgress() {
        // The duplicate guard sits between collecting a quest's rows and emitting it, so this pins that the
        // rows are still resolved for a quest that a later branch re-declares.
        QuestHudProvider provider = provider(
                branch("first", quest("hunter", "Hunter", requirement("bees"))),
                branch("second", quest("hunter", "Hunter again", requirement("hives"))));

        QuestHudPayload.Quest quest = provider.snapshot(new TestPlayer()).getQuests().get(0);

        assertEquals(1, quest.getRequirements().size());
        assertEquals(0.5, quest.getRequirements().get(0).getProgress(), 1e-9);
    }
}