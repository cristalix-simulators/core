package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.context.QuestRequirementContext;
import dev.matswuuu.simulator.reward.RewardService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

public class QuestService {

    private final ConfigSupplier<QuestConfig> questConfig;
    private final RequirementService requirementService;
    private final RewardService rewardService;
    private final List<QuestBranch> branches = new ArrayList<>();

    public QuestService(ConfigSupplier<QuestConfig> questConfig,
                        RequirementService requirementService,
                        RewardService rewardService) {
        this.questConfig = questConfig;
        this.requirementService = requirementService;
        this.rewardService = rewardService;
        init(questConfig.get());
        questConfig.onReload(this::clean, this::init);
    }

    private void init(QuestConfig config) {
        for (QuestBranchDefinition branchDefinition : config.getBranches()) {
            QuestBranch branch = new QuestBranch();
            branch.setId(branchDefinition.getId());
            branch.setDisplayName(branchDefinition.getDisplayName());
            List<QuestData> quests = new ArrayList<>();
            branch.setQuests(quests);
            if (branchDefinition.getQuests() != null) {
                for (QuestDefinition questDefinition : branchDefinition.getQuests()) {
                    QuestData quest = new QuestData();
                    quest.setId(questDefinition.getId());
                    quest.setRequirements(questDefinition.getRequirements() == null
                            ? new HashSet<>()
                            : new HashSet<>(questDefinition.getRequirements()));
                    quest.setRewards(questDefinition.getRewards());
                    quests.add(quest);
                }
            }
            branches.add(branch);
        }
    }

    private void clean(QuestConfig config) {
        branches.clear();
    }

    public List<QuestBranch> getBranches() {
        return Collections.unmodifiableList(branches);
    }

    public Optional<QuestBranch> getBranch(String branchId) {
        return branches.stream()
                .filter(branch -> branch.getId().equals(branchId))
                .findFirst();
    }

    public QuestBranch requireBranch(String branchId) {
        return getBranch(branchId)
                .orElseThrow(() -> new IllegalStateException("No quest branch found for %s".formatted(branchId)));
    }

    public Optional<QuestData> findQuest(String branchId, String questId) {
        return getBranch(branchId)
                .flatMap(branch -> branch.getQuests().stream()
                        .filter(quest -> quest.getId().equals(questId))
                        .findFirst());
    }

    public QuestData requireQuest(String branchId, String questId) {
        return findQuest(branchId, questId)
                .orElseThrow(() -> new IllegalStateException(
                        "No quest found for %s:%s".formatted(branchId, questId)));
    }

    public long countCompleted(SimulatorPlayer simulatorPlayer, String branchId) {
        QuestBranch branch = requireBranch(branchId);
        return branch.getQuests().stream()
                .filter(quest -> simulatorPlayer.getQuestStore().isCompleted(quest.getId()))
                .count();
    }

    /**
     * Claims a quest reward.
     *
     * @return true if the quest was claimed, false if it was already completed
     * @throws MenuException if the quest requirements are not met
     */
    public boolean claim(SimulatorPlayer simulatorPlayer, String branchId, String questId) {
        QuestBranch branch = requireBranch(branchId);
        QuestData quest = requireQuest(branchId, questId);
        if (simulatorPlayer.getQuestStore().isCompleted(quest.getId())) {
            return false;
        }
        if (!requirementService.areRequirementsCompleted(quest, new QuestRequirementContext(simulatorPlayer, branch, quest))) {
            throw new MenuException("Требования квеста не выполнены");
        }
        rewardService.reward(quest, simulatorPlayer);
        simulatorPlayer.getQuestStore().markCompleted(quest.getId());
        return true;
    }

}
