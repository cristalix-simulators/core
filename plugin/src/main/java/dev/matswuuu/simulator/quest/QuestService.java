package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

public class QuestService {

    private final ConfigSupplier<QuestConfig> questConfig;
    private final List<QuestBranch> branches = new ArrayList<>();

    public QuestService(ConfigSupplier<QuestConfig> questConfig) {
        this.questConfig = questConfig;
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

}
