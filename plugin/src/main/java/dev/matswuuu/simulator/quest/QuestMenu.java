package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.menu.GraphNodeSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;
import gg.cristalix.wada.color.Color;
import dev.matswuuu.simulator.reward.RewardService;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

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
     *
     * <p>This is reachable from a channel any client can write to: {@code ClaimQuestPayloadListener}
     * re-pushes the menu straight after a claim that {@code QuestService} has already accepted and stored. A
     * throw here would therefore leave the player holding a quest the menu never showed them — the node would
     * still read AVAILABLE, a second click would be refused as ALREADY_ACCEPTED, and nothing would be re-pushed
     * to recover.
     */
    public void open(SimulatorPlayer simulatorPlayer, String branchId) {
        List<QuestMenuPayload.QuestBranch> branches = new ArrayList<>();
        for (QuestBranchDefinition branchDefinition : questService.getQuestBranches()) {
            branches.add(new QuestMenuPayload.QuestBranch(
                    branchDefinition.getId(),
                    branchDefinition.getDisplayName(),
                    toQuests(simulatorPlayer, branchDefinition),
                    questService.isBranchAvailable(simulatorPlayer, branchDefinition)
            ));
        }


        var payload = new QuestMenuPayload(branches, toMenuSettings(questService.getMenuSettings()), branchId);
        messageService.send(simulatorPlayer.getPlayer(), QuestMenuPayload.OPEN_MENU, payload);
    }

    /**
     * One branch's quests, keyed by id, first declaration winning.
     *
     * <p>Resolved quest by quest rather than through a single {@code Collectors#toMap} because {@code toQuestData}
     * is the one resolve path in the quest code with no containment: it streams a quest's requirements and its
     * rewards into {@code RequirementService} and {@code RewardService}, and three config shapes reach a
     * {@code BigNumber#divide} or a dereference from there. {@code QuestService#isCompleted} and
     * {@code QuestHudProvider#toRow} already guard the same hazard on the paths they sit on; this is the third.
     *
     * <p>The catch is per quest rather than per menu on purpose. A malformed quest is one row of one branch, and
     * the menu is opened from a writable channel right after a claim has already mutated the store: a single
     * throw here costs the player every quest in the tree and leaves a quest they now hold invisible, which is
     * the dead end the containment exists to prevent. Containing per branch would still throw away a whole
     * branch for one bad row.
     */
    private Map<String, QuestMenuPayload.QuestData> toQuests(SimulatorPlayer simulatorPlayer,
                                                             QuestBranchDefinition branchDefinition) {
        Map<String, QuestMenuPayload.QuestData> quests = new LinkedHashMap<>();
        for (QuestDefinition questDefinition : branchDefinition.getQuests()) {
            quests.merge(questDefinition.getId(),
                    toQuestDataOrPlaceholder(simulatorPlayer, branchDefinition, questDefinition),
                    (first, _) -> first);
        }
        return quests;
    }

    private QuestMenuPayload.QuestData toQuestDataOrPlaceholder(SimulatorPlayer simulatorPlayer,
                                                               QuestBranchDefinition branchDefinition,
                                                               QuestDefinition questDefinition) {
        try {
            return toQuestData(simulatorPlayer, questDefinition);
        } catch (RuntimeException exception) {
            // Catches RuntimeException rather than Exception because nothing on this path declares a checked
            // one, and Error is deliberately left to propagate: swallowing a NoClassDefFoundError into a log
            // line would hide a broken runtime rather than a bad config row.
            log.warn("Could not resolve a quest for the menu, showing it without its contents. branchId={}, branchDisplayName={}, questId={}, reason={}",
                    branchDefinition.getId(), branchDefinition.getDisplayName(), questDefinition.getId(),
                    exception.getMessage(), exception);
            return toPlaceholderQuestData(simulatorPlayer, questDefinition);
        }
    }

    /**
     * A quest rendered with no requirements and no rewards.
     *
     * <p>A placeholder rather than a dropped entry: a quest the player can see but cannot complete is
     * recoverable — the node stays in the tree, so it still costs them nothing and the config row is still
     * diagnosable from the log line above. A quest missing from the tree reads as the feature being broken.
     *
     * <p>Layout is carried over rather than nulled because it is the one half of the row the client needs to
     * draw the node at all. {@code accepted} is read from the store, which is the one thing here that cannot
     * throw: without it a quest the player has already taken would render AVAILABLE and offer a second click
     * the server refuses, which is the dead end the containment above exists to prevent.
     */
    private QuestMenuPayload.QuestData toPlaceholderQuestData(SimulatorPlayer simulatorPlayer,
                                                             QuestDefinition questDefinition) {
        return new QuestMenuPayload.QuestData(
                questDefinition.getId(),
                questDefinition.getDisplayName(),
                List.of(),
                List.of(),
                toParents(questDefinition.getParents()),
                toNodeSettings(questDefinition.getNodeSettings()),
                simulatorPlayer.getQuestStore().getQuest(questDefinition.getId()).isPresent()
        );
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

    /**
     * Resolves one quest's requirements and rewards against the player. Throws whatever the requirement and
     * reward handlers throw — the containment lives in {@link #toQuestDataOrPlaceholder}, its only caller.
     */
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
                toParents(questDefinition.getParents()),
                toNodeSettings(questDefinition.getNodeSettings()),
                accepted
        );
    }

    /**
     * The parent ids as the client will read them. {@code QuestDefinition#parents} carries no
     * constraint, only an emptyList default, so validation does not turn away a config that sets the
     * key with nothing under it and the field arrives null. Written here rather than left, because
     * this is the one place the payload is built: absent means no parents, the reading
     * {@code QuestService#areParentsCompleted} already chose, and the client streams the list.
     */
    private static List<String> toParents(List<String> parents) {
        return parents == null ? Collections.emptyList() : parents;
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
