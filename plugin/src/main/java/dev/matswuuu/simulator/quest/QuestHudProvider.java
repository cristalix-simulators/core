package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the quest HUD snapshot for a player.
 *
 * <p>The HUD shows quests that are <em>available</em>: every parent complete, the quest itself not.
 * Completion is computed exactly as
 * {@link dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData#isCompleted()} computes it,
 * so the HUD and the quest menu can never disagree about whether a quest is done.
 */
public class QuestHudProvider {

    private final QuestService questService;
    private final RequirementService requirementService;

    public QuestHudProvider(QuestService questService, RequirementService requirementService) {
        this.questService = questService;
        this.requirementService = requirementService;
    }

    public QuestHudPayload snapshot(SimulatorPlayer player) {
        Map<String, List<QuestHudPayload.Requirement>> requirementsByQuest = new LinkedHashMap<>();
        Map<String, String> displayNamesByQuest = new LinkedHashMap<>();
        Map<String, List<String>> parentsByQuest = new LinkedHashMap<>();
        List<String> configOrder = new ArrayList<>();

        for (QuestBranchDefinition branch : questService.getQuestBranches()) {
            for (QuestDefinition definition : branch.getQuests()) {
                QuestRequirementContext context = new QuestRequirementContext(
                        player, player.getQuestStore().getQuest(definition.getId()).orElse(null));

                // Sorted because QuestDefinition#getRequirements is a Set: the client pairs
                // requirements to their rows by index, so the order has to be deterministic.
                List<QuestHudPayload.Requirement> requirements = sortedById(definition.getRequirements())
                        .stream()
                        .map(requirement -> toRow(
                                requirementService.getRequirementData(context, requirement)))
                        .toList();

                // Nothing enforces that a quest id is unique across branches, so two branches can
                // declare the same one. QuestMenu.open already collapses that with (first, _) -> first;
                // recording the id twice here would emit the quest twice and disagree with the menu about
                // the set. Read before the puts below, which is what makes it the "already seen" test.
                boolean alreadySeen = requirementsByQuest.containsKey(definition.getId());

                requirementsByQuest.put(definition.getId(), requirements);
                displayNamesByQuest.put(definition.getId(), definition.getDisplayName());
                parentsByQuest.put(definition.getId(), definition.getParents());
                if (!alreadySeen) {
                    configOrder.add(definition.getId());
                }
            }
        }

        return new QuestHudPayload(select(
                requirementsByQuest, displayNamesByQuest, parentsByQuest, configOrder));
    }

/**
     * A null requirement id sorts last instead of throwing.
     *
     * <p>{@code Requirement#id} carries no {@code @NotBlank} - unlike {@code QuestDefinition#id} - so a
     * config row may legitimately omit it. A plain {@code Comparator.comparing(Requirement::getId)}
     * would throw on such a row, and this runs from the shared 20-tick HUD poll, so the throw would
     * repeat for every online player on every tick instead of failing once at config load.
     *
     * <p>The null ordering has to be attached to the <em>key</em> comparator:
     * {@code Comparator.nullsLast(Comparator.comparing(Requirement::getId))} does not work, because
     * {@code nullsLast} guards the elements it is handed, and here the element - the {@code
     * Requirement} - is non-null while the null lives in the id it extracts. Guarding the elements
     * therefore still reaches {@code String#compareTo(null)} and throws. This form compares the
     * extracted ids and orders a null id last.
     *
     * <p>Sorting such a requirement last rather than filtering it out keeps it on the HUD: the player
     * can still see and work on it, whereas dropping it would silently hide progress they are making.
     */
    private static final Comparator<Requirement> BY_ID_NULLS_LAST =
            Comparator.comparing(Requirement::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    /**
     * Orders requirements so the client can pair them to their rows by index. Sorting by id is what
     * makes that pairing stable: {@code QuestDefinition#getRequirements} is a {@code Set} and
     * {@code docs/architecture.md} forbids depending on its iteration order. Sorting is also stable,
     * so requirements sharing an id keep their relative order.
     */
    static List<Requirement> sortedById(Collection<Requirement> requirements) {
        return requirements.stream()
                .sorted(BY_ID_NULLS_LAST)
                .toList();
    }

    /**
     * Projects the shared {@code RequirementData} onto the wire row.
     *
     * <p>The row carries no {@code BigNumber}: {@code BigNumber} has identity equality (its
     * {@code equals} methods are overloads, with no {@code equals(Object)}), so a payload containing
     * one would never compare equal to the previous snapshot and the server would re-send it on every
     * poll. It carries the preformatted {@code progressText} instead, so the colourised string is
     * produced once here rather than per client render.
     *
     * <p>A null or zero {@code required} is read as no progress rather than as an error — see
     * {@link #hasTarget(RequirementData)}.
     */
    static QuestHudPayload.Requirement toRow(RequirementData data) {
        RequirementDescription description = data.getDescription();
        String displayName = description == null ? "" : description.getDisplayName();
        boolean hasTarget = hasTarget(data);
        // With no target, RequirementData#getProgressText would dereference the null on either branch
        // before producing anything, and BigNumber.format already reads a null number as "0" — so "0" is
        // the same text the healthy path yields for a zero target.
        return new QuestHudPayload.Requirement(displayName,
                clampProgress(hasTarget ? data.getProgress() : 0),
                hasTarget ? data.getProgressText() : "0");
    }

    /**
     * Whether the requirement has a target to measure against.
     *
     * <p>{@code BigNumberRequirement#value} carries only {@code @NotNull} and no {@code @Positive}, and
     * Jakarta validation is enforced nowhere in {@code plugin}, so a config row may omit it or set it to
     * zero. Both reach this method through {@link #snapshot}: {@code RequirementHandler#getProgress} is
     * {@code completed.copy().divide(required).toDouble()}, and {@code BigNumber#divide} throws
     * {@code ArithmeticException} on a zero divisor while a null target is dereferenced outright. A
     * handler that overrides {@code getProgress} can also arrive here with a null or zero
     * {@code required} and a progress of its own.
     *
     * <p>Reporting no progress keeps the row on the HUD as work the player can still make, which is the
     * choice this class already makes for a requirement with no id.
     */
    private static boolean hasTarget(RequirementData data) {
        BigNumber required = data.getRequired();
        return required != null && required.toDouble() != 0;
    }

    /** Forces progress into [0, 1] and normalizes -0.0, which {@code Double.compare} treats as distinct. */
    static double clampProgress(double progress) {
        if (Double.isNaN(progress)) {
            return 0;
        }
        double clamped = Math.min(1, Math.max(0, progress));
        return clamped == 0 ? 0 : clamped;
    }

    static List<QuestHudPayload.Quest> select(Map<String, List<QuestHudPayload.Requirement>> requirementsByQuest,
                                              Map<String, String> displayNamesByQuest,
                                              Map<String, List<String>> parentsByQuest,
                                              List<String> configOrder) {
        Set<String> completed = new HashSet<>();
        for (Map.Entry<String, List<QuestHudPayload.Requirement>> entry : requirementsByQuest.entrySet()) {
            if (isCompleted(entry.getValue())) {
                completed.add(entry.getKey());
            }
        }

        List<QuestHudPayload.Quest> quests = new ArrayList<>();
        for (String questId : configOrder) {
            if (completed.contains(questId)) {
                continue;
            }
            // A null or dangling parent is treated as unsatisfied, so a missing parent can never
            // make a quest look available.
            List<String> parents = parentsByQuest.get(questId);
            if (parents == null || !completed.containsAll(parents)) {
                continue;
            }
            quests.add(new QuestHudPayload.Quest(
                    questId, displayNamesByQuest.get(questId), requirementsByQuest.get(questId)));
        }
        return quests;
    }

    private static boolean isCompleted(List<QuestHudPayload.Requirement> requirements) {
        // Vacuously true for an empty list, matching QuestMenuPayload.QuestData#isCompleted().
        // QuestDefinition#getRequirements is @NotEmpty so this cannot arise from config, but the
        // two views must agree by construction.
        return requirements.stream().allMatch(requirement -> requirement.getProgress() >= 1);
    }
}