package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.config.QuestMenuSettings;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.ResourceRequirement;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public class QuestService {

    /**
     * Why a claim did or did not hand the player the quest.
     *
     * <p>"Claim" here means <em>take</em> the quest, not collect its reward: reward claiming is a
     * separate concern that this does not implement.
     *
     * <p>A result rather than a boolean, so a caller can tell the player which rule refused them and
     * a test can assert which rule fired. Every value other than {@link #ACCEPTED} is also logged.
     */
    public enum ClaimResult {
        ACCEPTED,
        UNKNOWN_BRANCH,
        BRANCH_LOCKED,
        NOT_IN_BRANCH,
        ALREADY_ACCEPTED,
        PARENT_INCOMPLETE
    }

    private final RequirementService requirementService;
    private final ConfigSupplier<QuestConfig> questConfig;

    public QuestService(RequirementService requirementService,
                        ConfigSupplier<QuestConfig> questConfig) {
        this.questConfig = questConfig;
        this.requirementService = requirementService;
    }

    /**
     * Hands the player the quest, if they are allowed it.
     *
     * <p>This is the one place that decides whether a quest can be taken, because the quest menu and
     * the quest HUD read the same config and the same store. The claim payload listener is wired to
     * call this in a later change, and a client can write to the channel it listens on, so a check
     * that lived in that listener or in the menu would be one a crafted payload could walk around.
     *
     * <p>Order matters and reads as the rules a player already knows: the branch has to exist, then
     * be unlocked, then declare the quest, then the player must not already hold it, then every
     * parent must be finished.
     */
    public ClaimResult claim(SimulatorPlayer simulatorPlayer, String branchId, String questId) {
        Optional<QuestBranchDefinition> branch = getQuestBranchDefinition(branchId);
        if (branch.isEmpty()) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.UNKNOWN_BRANCH);
        }
        QuestBranchDefinition branchDefinition = branch.get();

        if (!isBranchAvailable(simulatorPlayer, branchDefinition)) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.BRANCH_LOCKED);
        }

        // Scoped to the branch on purpose: a quest id that resolves somewhere in the config is not
        // enough, because that somewhere may be a branch this player cannot reach.
        Optional<QuestDefinition> quest = branchDefinition.getQuests().stream()
                .filter(definition -> Objects.equals(definition.getId(), questId))
                .findFirst();
        if (quest.isEmpty()) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.NOT_IN_BRANCH);
        }
        QuestDefinition questDefinition = quest.get();

        PlayerQuestStore store = simulatorPlayer.getQuestStore();
        if (store.getQuest(questId).isPresent()) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.ALREADY_ACCEPTED);
        }

        if (!areParentsCompleted(simulatorPlayer, questDefinition)) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.PARENT_INCOMPLETE);
        }

        QuestData questData = new QuestData();
        questData.setId(questDefinition.getId());
        applyDefinition(questData, questDefinition);
        store.getQuests().put(questId, questData);

        NotificationService.send(simulatorPlayer, SimulatorI18n.QUEST_ACCEPTED, questDefinition.getDisplayName());
        restoreCompletionProgress(simulatorPlayer, questData);
        syncResourceProgress(simulatorPlayer, questData, null);

        return ClaimResult.ACCEPTED;
    }

    public void syncResourceProgress(SimulatorPlayer simulatorPlayer) {
        syncResourceProgress(simulatorPlayer, null);
    }

    public void syncResourceProgress(SimulatorPlayer simulatorPlayer, String resourceName) {
        for (QuestData quest : simulatorPlayer.getQuestStore().getQuests().values()) {
            syncResourceProgress(simulatorPlayer, quest, resourceName);
        }
    }

    private void syncResourceProgress(SimulatorPlayer simulatorPlayer, QuestData quest, String resourceName) {
        QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, quest);
        ResourceRequirement completedRequirement = null;
        for (Requirement requirement : quest.getRequirements()) {
            if (!(requirement instanceof ResourceRequirement resourceRequirement)
                    || resourceName != null && !resourceName.equals(resourceRequirement.getResourceName())) {
                continue;
            }

            BigNumber required = requirementService.getRequired(context, resourceRequirement);
            if (required == null || required.compareTo(BigNumber.ZERO) <= 0) {
                continue;
            }

            BigNumber previous = requirementService.getCompleted(context, resourceRequirement);
            if (previous.compareTo(required) >= 0) {
                continue;
            }

            BigNumber balance = simulatorPlayer.getResource(resourceRequirement.getResourceName())
                    .map(GameResource::getValue)
                    .orElse(BigNumber.ZERO);
            if (balance.compareTo(required) >= 0) {
                quest.getRequirementsProgress().put(requirement.getId(), required);
                completedRequirement = resourceRequirement;
            } else if (balance.compareTo(previous) != 0) {
                quest.getRequirementsProgress().put(requirement.getId(), balance);
            }
        }

        if (completedRequirement != null) {
            requirementService.callCompletedListeners(context, completedRequirement);
        }
    }

    public void restoreCompletionProgress(SimulatorPlayer simulatorPlayer) {
        for (QuestData quest : simulatorPlayer.getQuestStore().getQuests().values()) {
            restoreCompletionProgress(simulatorPlayer, quest);
        }
    }

    private void restoreCompletionProgress(SimulatorPlayer simulatorPlayer, QuestData quest) {
        QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, quest);
        CompleteQuestRequirement completedRequirement = null;
        for (Requirement requirement : quest.getRequirements()) {
            if (!(requirement instanceof CompleteQuestRequirement completeQuest)
                    || requirementService.isRequirementCompleted(context, completeQuest)) {
                continue;
            }

            BigNumber completed = new BigNumber(countCompletedQuests(context, completeQuest));
            if (completed.compareTo(requirementService.getCompleted(context, completeQuest)) <= 0) {
                continue;
            }

            quest.getRequirementsProgress().put(completeQuest.getId(), completed);
            if (requirementService.isRequirementCompleted(context, completeQuest)) {
                completedRequirement = completeQuest;
            }
        }

        if (completedRequirement != null) {
            requirementService.callCompletedListeners(context, completedRequirement);
        }
    }

    public long countCompletedQuests(QuestRequirementContext context, CompleteQuestRequirement requirement) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        String questId = requirement.getQuestId();
        String branchId = requirement.getBranchId();
        return simulatorPlayer.getQuestStore().getQuests().values().stream()
                .filter(candidate -> candidate != context.getQuest())
                .filter(candidate -> StringUtils.isBlank(questId) || StringUtils.equals(questId, candidate.getId()))
                .filter(candidate -> StringUtils.isBlank(branchId) || getQuestBranchByQuestId(candidate.getId())
                        .map(QuestBranchDefinition::getId)
                        .filter(branchId::equals)
                        .isPresent())
                .filter(candidate -> isCompleted(simulatorPlayer, candidate))
                .count();
    }

    /**
     * Whether every requirement of a held quest is met.
     *
     * <p>A requirement with no target to measure against is unmet, not skipped, so a misconfigured
     * target cannot make a quest look finished: {@code QuestHudProvider#toRow} reads the very same
     * row at progress {@code 0}, and a quest the HUD still offers must not be one this lets through
     * as complete.
     *
     * <p>A quest with no requirements cannot be finished. The map is empty only when every entry of the
     * configured {@code requirements} set was null and {@link #applyDefinition} dropped it — {@code
     * QuestDefinition#requirements} is {@code @NotEmpty}, so there is no legitimately requirement-less quest
     * to reach this. An empty map read vacuously as complete would report the quest as done on the very first
     * check and unlock its whole subtree, which is the unsafe direction: the player would be handed quests the
     * config never asked them to complete.
     *
     * <p>The target is read and checked before any progress is resolved rather than after, because
     * resolving it is what breaks. {@code RequirementHandler#getProgress} is
     * {@code completed.divide(required).toDouble()}, which throws {@code ArithmeticException} on a zero
     * divisor and dereferences a null outright. Validation rejects an absent target at load — the field is
     * {@code @NotNull} — but there is no {@code @Positive}, so a target of zero passes and is the
     * case that actually reaches the divide.
     */
    public boolean isCompleted(SimulatorPlayer simulatorPlayer, QuestData quest) {
        if (quest.getRequirements().isEmpty()) {
            return false;
        }
        QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, quest);
        for (Requirement requirement : quest.getRequirements()) {
            BigNumber required = requirementService.getRequired(context, requirement);
            if (required == null || required.toDouble() == 0) {
                return false;
            }
            // getRequirementProgress rather than getRequirementData, whose description is never read
            // here and whose other fields re-read the target already in hand. The target is read once
            // more inside getProgress, and it is the check above that keeps that read safe.
            if (requirementService.getRequirementProgress(context, requirement) < 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the player may open the branch, resolved from the requirements the branch itself
     * declares rather than from the state of the quests in it. A branch without requirements is
     * open to everyone, which is what every config written before this field existed gets.
     *
     * <p>The gate is a live read of player state, not a latch, because a branch has nowhere to
     * record progress of its own. That makes the answer only as stable as the requirement behind it:
     * a {@code rebirth} gate holds once met, while a {@code resource} gate opens when the balance
     * reaches the value and closes again when the player spends it.
     *
     * <p>Only the requirement types that read their progress out of player state answer against a
     * player context, and only the types that declare a target divide by one. A gate that does
     * neither makes the resolution throw rather than answer false: an unhandled type raises
     * {@link IllegalStateException} from {@link RequirementService}, and a missing or zero
     * {@code value} reaches {@code BigNumber#divide} as a null dereference or a zero divisor.
     * Validation rejects the missing target at load, but a zero target carries no {@code @Positive}
     * to catch it. Either way a misconfigured gate should cost that one branch rather than the whole
     * menu, so the throw is caught, logged, and the branch is locked.
     */
    public boolean isBranchAvailable(SimulatorPlayer simulatorPlayer,
                                      QuestBranchDefinition branchDefinition) {
        // No constraint on this field, only an emptySet default, so validation does not turn away a
        // config that sets the key with nothing under it and the field arrives null. Absent and empty
        // mean the same thing here — no gate — and returning early also keeps the null field away from
        // areRequirementsCompleted, which streams it directly.
        Set<Requirement> requirements = branchDefinition.getRequirements();
        if (requirements == null || requirements.isEmpty()) {
            return true;
        }

        try {
            return requirementService.areRequirementsCompleted(branchDefinition,
                    new PlayerRequirementContext(simulatorPlayer));
        } catch (RuntimeException exception) {
            log.warn("Could not resolve the requirements of a quest branch, locking it instead. branchId={}, branchDisplayName={}, reason={}",
                    branchDefinition.getId(), branchDefinition.getDisplayName(),
                    exception.getMessage(), exception);
            return false;
        }
    }

    /**
     * Whether every parent of the quest is finished. An unfinished or absent parent blocks, so a
     * parent id that names nothing can never make a quest look available.
     */
    private boolean areParentsCompleted(SimulatorPlayer simulatorPlayer, QuestDefinition questDefinition) {
        // No constraint at all on this field, only an emptyList default, so validation does not turn
        // away a config that sets parents with nothing under it and the field arrives null. Absent
        // means no parents, read the same way applyDefinition reads an absent list.
        List<String> parentIds = questDefinition.getParents() == null
                ? List.of()
                : questDefinition.getParents();
        PlayerQuestStore store = simulatorPlayer.getQuestStore();
        for (String parentId : parentIds) {
            QuestData parent = parentId == null ? null : store.getQuest(parentId).orElse(null);
            if (parent == null || !isCompleted(simulatorPlayer, parent)) {
                return false;
            }
        }
        return true;
    }

    private ClaimResult reject(SimulatorPlayer simulatorPlayer,
                               String branchId,
                               String questId,
                               ClaimResult result) {
        log.warn("Refused to give a quest. result={}, playerId={}, branchId={}, questId={}",
                result, simulatorPlayer.getId(), branchId, questId);
        return result;
    }

    public Optional<QuestDefinition> getQuestDefinition(String questId) {
        return Optional.ofNullable(questConfig.get().getQuestDefinition(questId));
    }

    public QuestDefinition requireQuestDefinition(String questId) {
        return getQuestDefinition(questId)
                .orElseThrow(() -> new IllegalStateException("No quest found for: %s".formatted(questId)));
    }

    public Optional<QuestBranchDefinition> getQuestBranchDefinition(String branchId) {
        return questConfig.get().getBranches().stream()
                .filter(branch -> branch.getId().equals(branchId))
                .findFirst();
    }

    public QuestBranchDefinition requireQuestBranchDefinition(String branchId) {
        return getQuestBranchDefinition(branchId)
                .orElseThrow(() -> new IllegalStateException("No quest branch found for: %s".formatted(branchId)));
    }

    /**
     * The branch declaring {@code questId}, or nothing when the config does not name it.
     *
     * <p>Read by the quest payout, so an absent branch list has to end the lookup rather than the
     * payout: {@code branches} is {@code @NotEmpty} and validation rejects the empty config at load,
     * but the caller only ever wants a branch id to publish, and a quest whose branch the config no
     * longer names must not take the payout down with it. Absent means the same thing as a quest in
     * no branch.
     */
    public Optional<QuestBranchDefinition> getQuestBranchByQuestId(String questId) {
        return getQuestBranches().stream()
                .filter(branch -> branch.getQuests().stream()
                        .anyMatch(quest -> quest.getId().equals(questId)))
                .findFirst();
    }

    public List<QuestBranchDefinition> getQuestBranches() {
        return questConfig.get().getBranches();
    }

    public QuestMenuSettings getMenuSettings() {
        return questConfig.get().getMenuSettings();
    }

    /**
     * Re-attaches the config half of every held quest, so a stored quest reflects the current
     * config rather than the copy that was current when it was accepted.
     *
     * <p>Run at load rather than at accept time: a config reload can change a quest's requirements
     * after a player accepted it, and the stored {@link QuestData} holds its own copy of them.
     */
    public void normalizeQuests(SimulatorPlayer simulatorPlayer) {
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        for (QuestData questData : questStore.getQuests().values()) {
            String questId = questData.getId();
            getQuestDefinition(questId).ifPresentOrElse(
                    questDefinition -> applyDefinition(questData, questDefinition),
                    () -> log.warn("Could not find the definition of a held quest, skipping it. playerId={}, questId={}",
                            simulatorPlayer.getId(), questId)
            );
        }
    }

    /**
     * Copies the config-owned half of a quest onto its held record.
     *
     * <p>Shared by {@link #claim} and {@link #normalizeQuests} so the two cannot drift: a quest
     * taken now and a quest loaded from storage have to end up in the same shape.
     *
     * <p>Duplicate requirement ids collapse rather than throwing, and the merge is live rather than
     * defensive. {@code Collectors#toMap} without a merge function raises on a duplicate key, but the field
     * cannot rule one out: {@code Requirement} is {@code @Data} over {@code id} and every subclass is
     * {@code @EqualsAndHashCode(callSuper = true) @Data}, so equality is the id <em>plus the subclass's own
     * fields</em>. Two config rows naming the same id with different values are unequal, so both survive the
     * {@code Set}, and the merge then decides between them by {@code HashSet} iteration order — which nothing
     * specifies and {@code docs/architecture.md} forbids depending on. Keeping the function means a config
     * that names one id twice costs the player whichever row the set happened to yield first rather than the
     * whole quest.
     *
     * <p>A null entry in the set is dropped, which is not the same thing as the null requirement id
     * that {@code QuestHudProvider#BY_ID_NULLS_LAST} sorts last. A null id is a real
     * {@link Requirement} with no name, so the client can still render it as a row; a null entry is
     * no object at all, with no id, no display name and no row to draw. Nothing can be shown for it,
     * so it is logged and skipped here rather than dereferenced. Unlike the absent-list guards, that
     * one is live: the element type is annotated {@code @Valid} with no {@code @NotNull}, so a null
     * entry satisfies validation and reaches this method.
     */
    private static void applyDefinition(QuestData questData, QuestDefinition questDefinition) {
        // A throw here fails a claim or a whole load outright, so every shape below is absorbed rather
        // than propagated. Config validation runs on load and does turn away some of them — an absent
        // @NotEmpty list never arrives — but it has no @NotNull on either element type, so a null entry
        // in a list does arrive. The two kinds of guard are labelled accordingly.
        Set<Requirement> configured = questDefinition.getRequirements();
        if (configured == null) {
            // Defence-in-depth. @NotEmpty on this field aborts the reload before an absent list can
            // reach here, so a validated config cannot take this branch. Absent means no requirements.
            questData.setRequirements(Collections.emptyMap());
        } else {
            List<Requirement> present = configured.stream()
                    .filter(Objects::nonNull)
                    .toList();
            if (present.size() != configured.size()) {
                // Live, and questId alone pins it: a malformed row is one defect in the config, shared
                // by every player rather than belonging to whichever one happened to claim it.
                log.warn("Dropped a null requirement entry from a quest definition. questId={}", questDefinition.getId());
            }
            // Unmodifiable to match the empty case and the rewards list below, so all three shapes a
            // stored quest can find its config half in are the same kind of collection.
            questData.setRequirements(Collections.unmodifiableMap(present.stream()
                    .collect(Collectors.toMap(Requirement::getId, Function.identity(), (first, _) -> first))));
        }
        // A real copy rather than handing the config's own list over: an alias would hand out the
        // config's own mutable ArrayList through QuestData#getRewards to every player, so a future
        // in-place edit of a config-owned list would reach into stored player data. List.copyOf cannot
        // be used for it, because that rejects null elements and this one is live for the same reason
        // as the requirement entry above. ArrayList plus unmodifiableList copies the list and keeps
        // its entries as they are. An absent list is defence-in-depth, as with the requirements set
        // above, and is read as an empty one so that this and that branch degrade identically.
        questData.setRewards(questDefinition.getRewards() == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(questDefinition.getRewards())));
    }
}
