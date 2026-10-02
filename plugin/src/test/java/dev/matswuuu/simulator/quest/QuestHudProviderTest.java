package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.ResourceRequirement;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static java.util.Collections.emptyList;

class QuestHudProviderTest {

    private static QuestHudPayload.Requirement at(double progress) {
        return new QuestHudPayload.Requirement("req", progress, "0 / 10");
    }

    private static List<String> ids(List<QuestHudPayload.Quest> quests) {
        return quests.stream().map(QuestHudPayload.Quest::getId).toList();
    }

    @Test
    void noParents_notComplete_isSelected() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.5)));
        Map<String, String> names = Map.of("a", "A");
        Map<String, List<String>> parents = Map.of("a", emptyList());

        List<QuestHudPayload.Quest> selected =
                QuestHudProvider.select(reqs, names, parents, List.of("a"));

        assertEquals(List.of("a"), ids(selected));
    }

    @Test
    void allRequirementsComplete_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void progressJustBelowOne_isNotComplete() {
        // The boundary worth pinning is the one just under 1. At exactly 1.0 the row is complete, which
        // allRequirementsComplete_isExcluded already covers; 0.999 is what a fraction that came out a
        // hair short has to keep the quest on the HUD.
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.999)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(List.of("a"), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void emptyRequirementList_isCompleteAndExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", emptyList());
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void incompleteParent_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("parent", List.of(at(0.5)));
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("parent", emptyList());
        parents.put("child", List.of("parent"));

        assertEquals(List.of("parent"), ids(QuestHudProvider.select(
                reqs, Map.of("parent", "P", "child", "C"), parents, List.of("parent", "child"))));
    }

    @Test
    void multipleParents_allMustBeComplete() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        reqs.put("b", List.of(at(0.5)));
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("a", emptyList());
        parents.put("b", emptyList());
        parents.put("child", Arrays.asList("a", "b"));

        List<String> selected = ids(QuestHudProvider.select(
                reqs, Map.of("a", "A", "b", "B", "child", "C"), parents, List.of("a", "b", "child")));

        assertEquals(List.of("b"), selected);
    }

    @Test
    void danglingParent_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = Map.of("child", List.of("does-not-exist"));

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("child", "C"), parents, List.of("child"))));
    }

    @Test
    void nullParents_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("child", List.of(at(0.0)));

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("child", "C"), new HashMap<>(), List.of("child"))));
    }

    @Test
    void configOrderIsPreserved() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("z", List.of(at(0.1)));
        reqs.put("a", List.of(at(0.1)));
        reqs.put("m", List.of(at(0.1)));
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("z", emptyList());
        parents.put("a", emptyList());
        parents.put("m", emptyList());

        List<String> selected = ids(QuestHudProvider.select(
                reqs, Map.of("z", "Z", "a", "A", "m", "M"), parents, List.of("z", "a", "m")));

        assertEquals(List.of("z", "a", "m"), selected);
    }

    @Test
    void selectionCarriesDisplayNameAndRequirements() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.25)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        QuestHudPayload.Quest quest = QuestHudProvider.select(
                reqs, Map.of("a", "Collect honey"), parents, List.of("a")).get(0);

        assertEquals("Collect honey", quest.getDisplayName());
        assertEquals(1, quest.getRequirements().size());
        assertEquals(0.25, quest.getRequirements().get(0).getProgress(), 1e-9);
    }

    @Test
    void progressAboveOne_isClampedToOne() {
        // The payload documents progress as [0, 1]; the provider is the one place that can enforce it.
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(new QuestHudPayload.Requirement("req", 1.5, "done")));

        assertEquals(1.0, QuestHudProvider.clampProgress(1.5), 1e-9);
    }

    @Test
    void negativeProgress_isClampedToZero() {
        assertEquals(0.0, QuestHudProvider.clampProgress(-0.5), 1e-9);
    }

    @Test
    void negativeZero_isNormalizedToPositiveZero() {
        // Lombok emits Double.compare for the primitive double, and that treats -0.0 as unequal to
        // 0.0. A provider oscillating between them would reopen the server's change-detection gate
        // and re-send the payload on every poll.
        assertEquals(1.0, Math.copySign(1.0, QuestHudProvider.clampProgress(-0.0)), 1e-9);
    }

    @Test
    void notANumber_becomesZero() {
        assertEquals(0.0, QuestHudProvider.clampProgress(Double.NaN), 1e-9);
    }

    private static Requirement requirementWithId(String id) {
        Requirement requirement = new ResourceRequirement();
        requirement.setId(id);
        return requirement;
    }

    @Test
    void sortedById_ordersAscending() {
        List<Requirement> sorted = QuestHudProvider.sortedById(Arrays.asList(
                requirementWithId("zebra"), requirementWithId("apple"), requirementWithId("mango")));

        assertEquals(List.of("apple", "mango", "zebra"), sorted.stream()
                .map(Requirement::getId).toList());
    }

    @Test
    void sortedById_keepsAlreadySortedInputIntact() {
        List<Requirement> sorted = QuestHudProvider.sortedById(Arrays.asList(
                requirementWithId("a"), requirementWithId("b")));

        assertEquals(List.of("a", "b"), sorted.stream().map(Requirement::getId).toList());
    }

    @Test
    void sortedById_handlesEmptyInput() {
        assertEquals(0, QuestHudProvider.sortedById(List.of()).size());
    }

    @Test
    void sortedById_sortsANullIdLastInsteadOfThrowing() {
        // Requirement#id has no @NotBlank, so a config row can omit it. snapshot() runs from the
        // shared 20-tick HUD poll, so throwing here would break every online player every tick.
        // Arrays.asList, not List.of: the expected list contains nulls and List.of rejects them.
        List<Requirement> sorted = QuestHudProvider.sortedById(Arrays.asList(
                requirementWithId(null), requirementWithId("apple")));

        assertEquals(Arrays.asList("apple", null), sorted.stream()
                .map(Requirement::getId).toList());
    }

    @Test
    void sortedById_nullIdsDoNotDisturbTheOrderOfTheOthers() {
        List<Requirement> sorted = QuestHudProvider.sortedById(Arrays.asList(
                requirementWithId(null), requirementWithId("zebra"), requirementWithId("apple"),
                requirementWithId(null), requirementWithId("mango")));

        assertEquals(Arrays.asList("apple", "mango", "zebra", null, null), sorted.stream()
                .map(Requirement::getId).toList());
    }

    @Test
    void toRow_populatesEveryWireField() {
        RequirementDescription description = new RequirementDescription();
        description.setDisplayName("Honey");
        RequirementData data = new RequirementData();
        data.setDescription(description);
        data.setRequired(new BigNumber(2000));
        data.setCompleted(new BigNumber(500));
        data.setProgress(0.25);

        QuestHudPayload.Requirement row = QuestHudProvider.toRow(data);

        assertNotNull(row.getDisplayName(), "displayName must never be null");
        assertNotNull(row.getProgressText(), "progressText must never be null");
        assertEquals("Honey", row.getDisplayName());
        assertEquals(0.25, row.getProgress(), 1e-9);
    }

    @Test
    void toRow_toleratesAMissingDescription() {
        RequirementData data = new RequirementData();
        data.setRequired(new BigNumber(10));
        data.setCompleted(new BigNumber(10));
        data.setProgress(1.0);

        assertEquals("", QuestHudProvider.toRow(data).getDisplayName());
    }

    @Test
    void toRow_survivesANullRequired() {
        // BigNumberRequirement#value is @NotNull with no @Positive, and Jakarta validation is enforced
        // nowhere in plugin, so a config row can omit it. RequirementData#getProgressText dereferences
        // required on both branches, and snapshot runs from the shared 20-tick HUD poll for every online
        // player, so this has to survive rather than throw.
        RequirementData data = new RequirementData();
        data.setCompleted(new BigNumber(5));
        data.setProgress(1.0);

        QuestHudPayload.Requirement row = QuestHudProvider.toRow(data);

        assertEquals(0.0, row.getProgress(), 1e-9, "no target means no progress, so the quest stays on the HUD");
        assertEquals("0", row.getProgressText());
    }

    @Test
    void toRow_survivesAZeroRequired() {
        // value: 0 makes BigNumber#divide throw ArithmeticException in RequirementHandler#getProgress.
        // A handler that overrides getProgress can still deliver such a row here.
        RequirementData data = new RequirementData();
        data.setRequired(BigNumber.ZERO);
        data.setCompleted(new BigNumber(5));
        data.setProgress(0.5);

        QuestHudPayload.Requirement row = QuestHudProvider.toRow(data);

        assertEquals(0.0, row.getProgress(), 1e-9, "a zero target measures nothing");
        assertEquals("0", row.getProgressText());
    }

    @Test
    void toRow_keepsProgressWhenTheTargetIsUsable() {
        // The guard must not swallow a legitimate row: 0 progress on a real target is still 0, but a
        // partial row below 1 has to keep its own value rather than collapsing to the no-target answer.
        RequirementData data = new RequirementData();
        data.setRequired(new BigNumber(10));
        data.setCompleted(new BigNumber(5));
        data.setProgress(0.5);

        QuestHudPayload.Requirement row = QuestHudProvider.toRow(data);

        assertEquals(0.5, row.getProgress(), 1e-9);
        assertTrue(row.getProgressText().contains("5"), row.getProgressText());
    }
}