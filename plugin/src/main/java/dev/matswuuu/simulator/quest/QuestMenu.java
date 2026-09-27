package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.MenuSettings;
import dev.matswuuu.simulator.quest.payload.NodeSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.requriement.RequirementService;
import gg.cristalix.wada.color.Color;
import dev.matswuuu.simulator.requriement.context.QuestRequirementContext;
import dev.matswuuu.simulator.reward.RewardService;

import java.util.*;
import java.util.stream.Collectors;

public class QuestMenu {

    private final QuestService questService;
    private final RequirementService requirementService;
    private final RewardService rewardService;
    private final MessageService messageService;

    public QuestMenu(QuestService questService,
                     RequirementService requirementService,
                     RewardService rewardService,
                     MessageService messageService) {
        this.questService = questService;
        this.requirementService = requirementService;
        this.rewardService = rewardService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        List<QuestMenuPayload.QuestBranch> branches = new ArrayList<>();
        for (QuestBranchDefinition branchDefinition : questService.getQuestBranches()) {
            var quests = branchDefinition.getQuests().stream()
                    .collect(Collectors.toMap(
                            QuestDefinition::getId,
                            questDefinition -> toQuestData(simulatorPlayer, questDefinition),
                            (first, second) -> first,
                            LinkedHashMap::new
                    ));

            branches.add(new QuestMenuPayload.QuestBranch(
                    branchDefinition.getDisplayName(),
                    quests
            ));
        }


        var payload = new QuestMenuPayload(branches, toMenuSettings(questService.getMenuSettings()));
        messageService.send(simulatorPlayer.getPlayer(), QuestMenuPayload.OPEN_MENU, payload);
    }

    private MenuSettings toMenuSettings(dev.matswuuu.simulator.quest.config.QuestMenuSettings settings) {
        if (settings == null) {
            return null;
        }
        dev.matswuuu.simulator.quest.config.QuestMenuSettings.LinkColors colors = settings.getLinkColors();
        MenuSettings.LinkColors payloadColors = colors == null ? null
                : new MenuSettings.LinkColors(
                        toDecimal(colors.getLockedFill()),
                        toDecimal(colors.getLockedStroke()),
                        toDecimal(colors.getAvailableFill()),
                        toDecimal(colors.getAvailableStroke()),
                        toDecimal(colors.getUnlockedFill()),
                        toDecimal(colors.getUnlockedStroke()),
                        toDecimal(colors.getExcludedFill()),
                        toDecimal(colors.getExcludedStroke())
                );
        return new MenuSettings(
                settings.getBackgroundTexture(),
                settings.getBackgroundMode() == null ? null : settings.getBackgroundMode().name(),
                settings.getBackgroundParallax(),
                settings.getBackgroundWidth(),
                settings.getBackgroundHeight(),
                settings.getDecorDisplays(),
                settings.getDecorCount(),
                settings.getDecorFrames(),
                settings.isDottedBackground(),
                payloadColors,
                settings.getMinScale(),
                settings.getMaxScale(),
                toList(settings.getList())
        );
    }

    private MenuSettings.QuestList toList(dev.matswuuu.simulator.quest.config.QuestMenuSettings.QuestList list) {
        if (list == null) {
            return null;
        }
        return new MenuSettings.QuestList(toDecimal(list.getSelectedColor()), list.getSelectedScale());
    }

    private static Integer toDecimal(Color color) {
        return color == null ? null : color.getDecimal();
    }

    private QuestMenuPayload.QuestData toQuestData(SimulatorPlayer simulatorPlayer,
                                                   QuestDefinition questDefinition) {
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        QuestData questData = questStore.getQuest(questDefinition.getId()).orElse(null);
        QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, questData);

        List<QuestMenuPayload.Requirement> requirements = questDefinition.getRequirements().stream()
                .map(requirement -> new QuestMenuPayload.Requirement(
                        requirementService.getDescription(context, requirement),
                        requirementService.getRequirementProgress(context, requirement)
                ))
                .toList();

        List<QuestMenuPayload.Reward> rewards = questDefinition.getRewards().stream()
                .map(reward -> new QuestMenuPayload.Reward(
                        rewardService.getDescription(simulatorPlayer, null, reward)
                ))
                .toList();

        return new QuestMenuPayload.QuestData(
                questDefinition.getId(),
                questDefinition.getDisplayName(),
                requirements,
                rewards,
                questDefinition.getParents(),
                toNodeSettings(questDefinition.getNodeSettings())
        );
    }

    private NodeSettings toNodeSettings(dev.matswuuu.simulator.quest.config.NodeSettings nodeSettings) {
        if (nodeSettings == null) {
            return null;
        }
        return new NodeSettings(
                nodeSettings.getPos(),
                nodeSettings.getRotation(),
                nodeSettings.getTexture(),
                nodeSettings.getLocked(),
                nodeSettings.getExcluded(),
                nodeSettings.getAvailable(),
                nodeSettings.getAffordable(),
                nodeSettings.getUnlocked(),
                toDecimal(nodeSettings.getDefaultColor()),
                toDecimal(nodeSettings.getHoverColor()),
                toDecimal(nodeSettings.getActiveColor()),
                toDecimal(nodeSettings.getNonActiveColor())
        );
    }

}
