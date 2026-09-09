package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.requirement.QuestRequirement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QuestMenu {

    private final QuestService questService;
    private final MessageService messageService;

    public QuestMenu(QuestService questService,
                     MessageService messageService) {
        this.questService = questService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        List<QuestMenuPayload.QuestBranch> branches = new ArrayList<>();
        for (QuestBranch branch : questService.getBranches()) {
            Map<String, QuestMenuPayload.QuestData> quests = new LinkedHashMap<>();
            if (branch.getQuests() != null) {
                for (QuestData quest : branch.getQuests()) {
                    if (quest == null || quest.getId() == null) {
                        continue;
                    }
                    List<QuestRequirement> requirements = new ArrayList<>();
                    if (quest.getRequirements() != null) {
                        quest.getRequirements().forEach(requirement -> {
                            if (requirement != null && requirement.getId() != null) {
                                requirements.add(new QuestRequirement(requirement.getId()));
                            }
                        });
                    }
                    quests.put(quest.getId(), new QuestMenuPayload.QuestData(
                            quest.getId(),
                            requirements,
                            quest.getRewards()
                    ));
                }
            }
            branches.add(new QuestMenuPayload.QuestBranch(
                    branch.getId(),
                    branch.getDisplayName(),
                    quests
            ));
        }
        messageService.send(simulatorPlayer.getPlayer(), QuestMenuPayload.OPEN_MENU, new QuestMenuPayload(branches));
    }

}
