package dev.matswuuu.simulator.quest.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestMenu;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.quest.payload.QuestClaimPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

/**
 * Answers the client's request to take a quest.
 *
 * <p>A transport adapter and nothing else: {@link QuestService#claim} decides, this reports and
 * refreshes. Claiming is total over the two ids the payload carries — a null branch id or a null
 * quest id off a crafted message resolves to a {@link QuestService.ClaimResult} rather than
 * throwing — so there is nothing here to guard against one.
 */
public class ClaimQuestPayloadListener implements PayloadListener<QuestClaimPayload> {

    private final QuestService questService;
    private final QuestMenu questMenu;

    public ClaimQuestPayloadListener(QuestService questService,
                                     QuestMenu questMenu) {
        this.questService = questService;
        this.questMenu = questMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return QuestClaimPayload.REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull QuestClaimPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String branchId = payload.getBranchId();
        String questId = payload.getQuestId();

        QuestService.ClaimResult result = questService.claim(simulatorPlayer, branchId, questId);
        if (result != QuestService.ClaimResult.ACCEPTED) {
            reportRefusal(simulatorPlayer, result);
            return;
        }

        // Re-push rather than answer with an ack: QuestClaimPayload declares a request channel and no
        // response one, so the branch payload is the only thing a claim can be answered with, and it
        // is the server that decides what the branch now holds. Re-opening the same branch keeps the
        // player where they were, so they can take the next quest in the tree without navigating
        // back to it.
        questMenu.open(simulatorPlayer, branchId);
    }

    /**
     * Tells the player why a claim was refused — per reason and in the player's language, rather
     * than one prefix around a result constant the player has no way to read.
     *
     * <p>Only the three refusals a player can reach are narrated. {@code UNKNOWN_BRANCH} and
     * {@code NOT_IN_BRANCH} exist for a crafted payload: the menu cannot produce them, and
     * {@code claim} resolves the quest within the branch it has already matched, so a player who
     * reaches one has found a bug rather than made a mistake. Those two stay in the log line
     * {@code QuestService#reject} already writes for every refusal.
     */
    private void reportRefusal(SimulatorPlayer simulatorPlayer, QuestService.ClaimResult result) {
        switch (result) {
            case BRANCH_LOCKED -> NotificationService.fail(simulatorPlayer, "§cВетка заданий пока закрыта");
            case ALREADY_ACCEPTED -> NotificationService.fail(simulatorPlayer, "§cВы уже взяли это задание");
            case PARENT_INCOMPLETE -> NotificationService.fail(simulatorPlayer, "§cЗавершите предыдущее задание");
            case UNKNOWN_BRANCH, NOT_IN_BRANCH -> {
                // Unreachable from the menu, so there is no player-facing wording to give them.
            }
            case ACCEPTED -> {
                // Not a refusal. The caller has already branched on it.
            }
        }
    }
}
