package dev.matswuuu.simulator.quest;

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

                requirementsByQuest.put(definition.getId(), requirements);
                displayNamesByQuest.put(definition.getId(), definition.getDisplayName());
                parentsByQuest.put(definition.getId(), definition.getParents());
                configOrder.add(definition.getId());
            }
        }

        return new QuestHudPayload(select(
                requirementsByQuest, displayNamesByQuest, parentsByQuest, configOrder));
    }

    /**
     * Orders requirements so the client can pair them to their rows by index. Sorting by id is what
     * makes that pairing stable: {@code QuestDefinition#getRequirements} is a {@code Set} and
     * {@code docs/architecture.md} forbids depending on its iteration order.
     */
    static List<Requirement> sortedById(Collection<Requirement> requirements) {
        return requirements.stream()
                .sorted(Comparator.comparing(Requirement::getId))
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
     */
    static QuestHudPayload.Requirement toRow(RequirementData data) {
        RequirementDescription description = data.getDescription();
        String displayName = description == null ? "" : description.getDisplayName();
        return new QuestHudPayload.Requirement(displayName, clampProgress(data.getProgress()), data.getProgressText());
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