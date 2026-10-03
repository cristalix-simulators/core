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
 * refreshes. Nothing here throws — the channel is writable by any client, so a malformed payload
 * has to cost one request and not the listener's thread.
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
            NotificationService.fail(simulatorPlayer, "§cНе удалось начать задание: %s", result);
            return;
        }

        // Re-push rather than answer with an ack: one payload refreshes the node state, the list
        // glyphs and the branch counts together, and the accepted quest renders as PARTIAL because
        // the server said so. Re-opening the same branch keeps the player where they were, so they
        // can take the next quest in the tree without navigating back to it.
        questMenu.open(simulatorPlayer, branchId);
    }
}
