package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.config.QuestMenuSettings;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.reward.RewardService;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public class QuestService {

    private final RequirementService requirementService;
    private final RewardService rewardService;
    private final ConfigSupplier<QuestConfig> questConfig;

    public QuestService(RequirementService requirementService,
                        RewardService rewardService,
                        ConfigSupplier<QuestConfig> questConfig) {
        this.questConfig = questConfig;
        this.requirementService = requirementService;
        this.rewardService = rewardService;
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

    public void normalizeQuests(SimulatorPlayer simulatorPlayer) {
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        for (QuestData questData : questStore.getQuests().values()) {
            String questId = questData.getId();
            getQuestDefinition(questId).ifPresentOrElse(
                    questDefinition -> normalizeQuest(questData, questDefinition),
                    () -> log.warn("No quest found. playerId={}, questId={}", simulatorPlayer.getId(), questData)
            );
        }
    }

    private void normalizeQuest(QuestData questData, QuestDefinition questDefinition) {
        questData.setRequirements(questDefinition.getRequirements().stream()
                .collect(Collectors.toMap(Requirement::getId, Function.identity())));
        questData.setRewards(questData.getRewards());
    }

}
