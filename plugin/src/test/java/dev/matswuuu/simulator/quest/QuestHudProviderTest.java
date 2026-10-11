package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestHudProviderTest {

    /**
     * The completed side of the one requirement this suite resolves, held in a field so a test can
     * move progress without registering a second handler. Fresh per test: JUnit's default lifecycle
     * builds a new test instance per method.
     */
    private final BigNumber completed = new BigNumber(0);

    private RequirementService requirementService;
    private QuestTestFixture.TestPlayer player;
    private QuestHudProvider provider;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        // Registered once, up front, rather than per progress() call: RequirementService#registerHandler
        // adds to a HashSet instead of replacing, so a second call would leave two handlers matching the
        // same context and requirement pair and findFirst would pick between them by identity-hash order.
        // The fixture handler re-reads its captured BigNumber on every call, so moving that one value is
        // what changes progress, and RequirementHandler#getProgress copies before dividing, so nothing
        // else observes the mutation. BigNumber publishes only ZERO, hence the written-out target.
        requirementService.registerHandler(QuestTestFixture.handler(new BigNumber(1), completed));
        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());
        provider = new QuestHudProvider(questService(), requirementService);
    }

    private QuestService questService() {
        List<QuestDefinition> definitions = new ArrayList<>();
        for (String id : new String[]{"first", "second", "third"}) {
            QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
            requirement.setId("req-" + id);
            QuestDefinition definition = new QuestDefinition();
            definition.setId(id);
            definition.setDisplayName(id);
            definition.setRequirements(Set.of(requirement));
            definition.setRewards(Collections.emptyList());
            definition.setParents(Collections.emptyList());
            definitions.add(definition);
        }

        QuestBranchDefinition branch = new QuestBranchDefinition();
        branch.setId("main");
        branch.setDisplayName("Main");
        branch.setQuests(definitions);

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch));

        return new QuestService(requirementService, QuestTestFixture.config(config));
    }

    /** Moves the value the registered handler reports, so progress reads as the given fraction. */
    private void progress(double fraction) {
        completed.set(new BigNumber(fraction));
    }

    private void hold(String questId) {
        QuestData quest = new QuestData();
        quest.setId(questId);
        player.getQuestStore().getQuests().put(questId, quest);
    }

    @Test
    void snapshot_emptyStore_hasNoQuests() {
        assertEquals(0, provider.snapshot(player).getQuests().size(),
                "a player holding nothing has no HUD quests");
    }

    @Test
    void snapshot_listsExactlyTheHeldQuests() {
        hold("first");
        hold("third");

        List<String> ids = provider.snapshot(player).getQuests().stream()
                .map(QuestHudPayload.Quest::getId)
                .toList();

        assertEquals(List.of("first", "third"), ids, "only held quests may appear");
    }

    /**
     * Two snapshots of one unchanged store must be equal: the poll compares the fresh payload against
     * the last one to decide whether to ship {@code sim:update-hud}, so an unequal pair re-sends on
     * every 20-tick poll for every online player.
     *
     * <p>This pins payload equality as a property, not the ordering: the store's key set is the same
     * across both calls, so it would iterate identically either way.
     * {@code snapshot_ordersByConfigAppearanceNotByStoreOrder} is what pins the config-order sort.
     */
    @Test
    void snapshot_isStableAcrossCalls() {
        hold("first");
        hold("second");
        hold("third");
        progress(0.5);

        assertEquals(provider.snapshot(player), provider.snapshot(player),
                "an unchanged store must produce an equal payload so the poll stops re-sending");
    }

    @Test
    void snapshot_ordersByConfigAppearanceNotByStoreOrder() {
        Map<String, QuestData> quests = new HashMap<>();
        for (String id : new String[]{"first", "second", "third"}) {
            QuestData quest = new QuestData();
            quest.setId(id);
            quests.put(id, quest);
        }
        player.getQuestStore().setQuests(quests);
        progress(0.5);

        List<String> ids = provider.snapshot(player).getQuests().stream()
                .map(QuestHudPayload.Quest::getId)
                .toList();

        assertEquals(List.of("first", "second", "third"), ids,
                "quest order must come from the config, not from the store's iteration order");
    }

    @Test
    void snapshot_dropsAQuestThePlayerHasFinished() {
        hold("first");
        hold("second");
        progress(1.0);

        assertEquals(List.of(), provider.snapshot(player).getQuests().stream()
                        .map(QuestHudPayload.Quest::getId).toList(),
                "a quest with every requirement met is no longer something to work on");
    }

    @Test
    void snapshot_changesWhenProgressChanges() {
        hold("first");
        progress(0.25);
        QuestHudPayload before = provider.snapshot(player);

        progress(0.75);
        QuestHudPayload after = provider.snapshot(player);

        assertNotEquals(before, after, "a progress change must produce a different payload");
    }

    @Test
    void snapshot_carriesTheRequirementRows() {
        hold("first");
        progress(0.5);

        QuestHudPayload.Quest quest = provider.snapshot(player).getQuests().get(0);

        assertEquals("first", quest.getId(), "the held quest must be the one reported");
        assertEquals(1, quest.getRequirements().size(), "one requirement must produce one row");
        assertEquals(0.5, quest.getRequirements().get(0).getProgress(), 1e-9,
                "the row must carry the resolved progress");
    }

    /** A quest deleted from config must not break the poll or appear. */
    @Test
    void snapshot_skipsAHeldQuestWhoseDefinitionIsGone() {
        hold("first");
        hold("deleted-from-config");
        progress(0.5);

        List<String> ids = provider.snapshot(player).getQuests().stream()
                .map(QuestHudPayload.Quest::getId)
                .toList();

        assertTrue(ids.contains("first"), "the resolvable quest must still appear");
        assertTrue(!ids.contains("deleted-from-config"),
                "a held quest with no definition must be skipped, not rendered");
    }
}
