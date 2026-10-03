package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.config.QuestMenuSettings;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import lombok.extern.slf4j.Slf4j;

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
        return ClaimResult.ACCEPTED;
    }

    /**
     * Whether every requirement of a held quest is met.
     *
     * <p>A requirement with no target to measure against is unmet, not skipped, so a misconfigured
     * target cannot make a quest look finished: {@code QuestHudProvider#toRow} reads the very same
     * row at progress {@code 0}, and a quest the HUD still offers must not be one this lets through
     * as complete.
     *
     * <p>The target is read and checked before any progress is resolved rather than after, because
     * resolving it is what breaks. The target carries only {@code @NotNull} and no
     * {@code @Positive}, Jakarta validation is enforced nowhere in {@code plugin}, and
     * {@code RequirementHandler#getProgress} is {@code completed.divide(required)} — which throws
     * {@code ArithmeticException} on a zero divisor and dereferences a null outright.
     */
    public boolean isCompleted(SimulatorPlayer simulatorPlayer, QuestData quest) {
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
     * {@code value} reaches {@code BigNumber#divide} as a null dereference or a zero divisor. Both
     * are reachable from config, since Jakarta validation is enforced nowhere in {@code plugin}, and
     * a misconfigured gate should cost that one branch rather than the whole menu, so the throw is
     * caught, logged, and the branch is locked.
     */
    public boolean isBranchAvailable(SimulatorPlayer simulatorPlayer,
                                      QuestBranchDefinition branchDefinition) {
        if (branchDefinition.getRequirements().isEmpty()) {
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
        PlayerQuestStore store = simulatorPlayer.getQuestStore();
        for (String parentId : questDefinition.getParents()) {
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
     * <p>Duplicate requirement ids collapse rather than throwing. {@code Collectors#toMap} without a
     * merge function raises on a duplicate key, and the merge function is defensive rather than
     * reachable: {@code requirements} is a {@code Set} and {@code Requirement} compares by id, so a
     * config cannot name one id twice. Keeping it means a future requirement type with a looser
     * equals costs the player one requirement rather than the whole quest.
     *
     * <p>A null entry in the set is dropped, which is not the same thing as the null requirement id
     * that {@code QuestHudProvider#BY_ID_NULLS_LAST} sorts last. A null id is a real
     * {@link Requirement} with no name, so the client can still render it as a row; a null entry is
     * no object at all, with no id, no display name and no row to draw. Nothing can be shown for it,
     * so it is logged and skipped here rather than dereferenced.
     */
    private static void applyDefinition(QuestData questData, QuestDefinition questDefinition) {
        // One rule covers every guard below. This runs on the claim path, a client can reach that
        // path, and the config is not validated: there is no jakarta Validator in plugin, so the
        // @NotEmpty and @NotNull on QuestDefinition describe an intent that rejects nothing. A
        // malformed list or entry is therefore dropped and logged here instead of thrown, which keeps
        // one bad config row from turning into a failed claim or a failed load.
        Set<Requirement> configured = questDefinition.getRequirements();
        if (configured == null) {
            // The same decision as the rewards guard below, read the same way: QuestDefinition declares
            // this @NotEmpty but gives it no initialiser, so a config that omits it hands over null.
            // A quest with no requirements configured is a quest with no requirements, not a broken one.
            questData.setRequirements(Collections.emptyMap());
        } else {
            List<Requirement> present = configured.stream()
                    .filter(Objects::nonNull)
                    .toList();
            if (present.size() != configured.size()) {
                // Quest id only. The row is malformed config, so it is the same defect for every player
                // and naming one would repeat an identical warning once per player who touches the quest.
                log.warn("Dropped a null requirement entry from a quest definition. questId={}", questDefinition.getId());
            }
            questData.setRequirements(present.stream()
                    .collect(Collectors.toMap(Requirement::getId, Function.identity(), (first, _) -> first)));
        }
        // A real copy rather than handing the config's own list over: an alias would leave the
        // stored quest reading whatever the config says now instead of the snapshot it was claimed
        // with. List.copyOf cannot be used for it, because that rejects null elements and a rewards
        // entry written as a bare "-" arrives as one — nothing in plugin rejects it at load, since
        // Jakarta validation is enforced nowhere. ArrayList plus unmodifiableList copies the list and
        // keeps its entries as they are. A null rewards list stays null for the same reason:
        // QuestDefinition#rewards has no initialiser and its @NotEmpty is not enforced, so a config
        // can omit the list outright.
        questData.setRewards(questDefinition.getRewards() == null
                ? null
                : Collections.unmodifiableList(new ArrayList<>(questDefinition.getRewards())));
    }
}
