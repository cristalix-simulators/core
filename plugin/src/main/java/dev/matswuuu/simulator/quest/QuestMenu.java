package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.menu.GraphNodeSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;
import gg.cristalix.wada.color.Color;
import dev.matswuuu.simulator.reward.RewardService;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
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
        open(simulatorPlayer, null);
    }

    /**
     * Opens the quest menu, opening the branch with the id {@code branchId}. A null id leaves the choice to the
     * client, which opens the first branch.
     */
    public void open(SimulatorPlayer simulatorPlayer, String branchId) {
        List<QuestMenuPayload.QuestBranch> branches = new ArrayList<>();
        var context = new PlayerRequirementContext(simulatorPlayer);
        for (QuestBranchDefinition branchDefinition : questService.getQuestBranches()) {
            var quests = branchDefinition.getQuests().stream()
                    .collect(Collectors.toMap(
                            QuestDefinition::getId,
                            questDefinition -> toQuestData(simulatorPlayer, questDefinition),
                            (first, _) -> first,
                            LinkedHashMap::new
                    ));

            branches.add(new QuestMenuPayload.QuestBranch(
                    branchDefinition.getId(),
                    branchDefinition.getDisplayName(),
                    quests,
                    isBranchAvailable(context, branchDefinition)
            ));
        }


        var payload = new QuestMenuPayload(branches, toMenuSettings(questService.getMenuSettings()), branchId);
        messageService.send(simulatorPlayer.getPlayer(), QuestMenuPayload.OPEN_MENU, payload);
    }

    /**
     * Whether the player may open the branch, resolved from the requirements the branch itself
     * declares rather than from the state of the quests in it. A branch without requirements is
     * open to everyone, which is what every config written before this field existed gets.
     *
     * <p>The gate is a live read of player state, not a latch, because a branch has nowhere to
     * record progress of its own. That makes the answer only as stable as the requirement behind
     * it: a {@code rebirth} gate holds once met, while a {@code resource} gate opens when the
     * balance reaches the value and closes again when the player spends it.
     *
     * <p>Only the requirement types that read their progress out of player state answer against a
     * player context. A type that does not makes {@link RequirementService} throw, and a mis-typed
     * branch gate should cost that one branch rather than the whole menu, so the miss is caught,
     * logged, and the branch is locked.
     */
    private boolean isBranchAvailable(PlayerRequirementContext context,
                                      QuestBranchDefinition branchDefinition) {
        if (branchDefinition.getRequirements().isEmpty()) {
            return true;
        }

        try {
            return requirementService.areRequirementsCompleted(branchDefinition, context);
        } catch (IllegalStateException exception) {
            log.warn("Could not resolve the requirements of a quest branch, locking it instead. branchId={}, branchDisplayName={}, reason={}",
                    branchDefinition.getId(), branchDefinition.getDisplayName(),
                    exception.getMessage(), exception);
            return false;
        }
    }

    private MenuBackgroundSettings toMenuSettings(dev.matswuuu.simulator.quest.config.QuestMenuSettings settings) {
        if (settings == null) {
            return null;
        }
        dev.matswuuu.simulator.quest.config.QuestMenuSettings.LinkColors colors = settings.getLinkColors();
        MenuBackgroundSettings.LinkColors payloadColors = colors == null ? null
                : new MenuBackgroundSettings.LinkColors(
                        toDecimal(colors.getLockedFill()),
                        toDecimal(colors.getLockedStroke()),
                        toDecimal(colors.getAvailableFill()),
                        toDecimal(colors.getAvailableStroke()),
                        toDecimal(colors.getUnlockedFill()),
                        toDecimal(colors.getUnlockedStroke()),
                        toDecimal(colors.getExcludedFill()),
                        toDecimal(colors.getExcludedStroke())
                );
        return new MenuBackgroundSettings(
                settings.getBackgroundTexture(),
                settings.getBackgroundMode() == null ? null : settings.getBackgroundMode().name(),
                settings.getBackgroundParallax(),
                settings.getBackgroundWidth(),
                settings.getBackgroundHeight(),
                settings.isDottedBackground(),
                settings.getMinScale(),
                settings.getMaxScale(),
                settings.getDecorDisplays(),
                settings.getDecorCount(),
                settings.getDecorFrames(),
                payloadColors,
                toList(settings.getList())
        );
    }

    private MenuBackgroundSettings.QuestList toList(dev.matswuuu.simulator.quest.config.QuestMenuSettings.QuestList list) {
        if (list == null) {
            return null;
        }
        return new MenuBackgroundSettings.QuestList(toDecimal(list.getSelectedColor()), list.getSelectedScale());
    }

    private static Integer toDecimal(Color color) {
        return color == null ? null : color.getDecimal();
    }

    private QuestMenuPayload.QuestData toQuestData(SimulatorPlayer simulatorPlayer,
                                                   QuestDefinition questDefinition) {
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        QuestData questData = questStore.getQuest(questDefinition.getId()).orElse(null);

        QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, questData);
        List<RequirementData> requirements = requirementService.getRequirementsData(context, questDefinition.getRequirements());

        List<QuestMenuPayload.Reward> rewards = questDefinition.getRewards().stream()
                .map(reward -> new QuestMenuPayload.Reward(
                        rewardService.getDescription(simulatorPlayer, null, reward),
                        rewardService.getQuantity(simulatorPlayer, reward),
                        reward.getDisplay()
                ))
                .toList();

        // Reuses the store lookup already made above for the requirement context rather than reading
        // the store a second time. The client needs the flag: without it an accepted, unfinished
        // quest still reads as AVAILABLE and offers a second click that the server refuses.
        boolean accepted = questData != null;

        return new QuestMenuPayload.QuestData(
                questDefinition.getId(),
                questDefinition.getDisplayName(),
                requirements,
                rewards,
                questDefinition.getParents(),
                toNodeSettings(questDefinition.getNodeSettings()),
                accepted
        );
    }

    private GraphNodeSettings toNodeSettings(dev.matswuuu.simulator.quest.config.NodeSettings nodeSettings) {
        if (nodeSettings == null) {
            return null;
        }
        return new GraphNodeSettings(
                nodeSettings.getPos(),
                nodeSettings.getRotation(),
                nodeSettings.getSize(),
                nodeSettings.getTexture(),
                nodeSettings.getLocked(),
                nodeSettings.getExcluded(),
                nodeSettings.getAvailable(),
                nodeSettings.getAffordable(),
                nodeSettings.getUnlocked()
        );
    }

}
