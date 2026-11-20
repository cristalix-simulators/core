package dev.matswuuu.simulator.quest.listener;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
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
     * <p>{@code UNKNOWN_BRANCH} and {@code NOT_IN_BRANCH} mean the click matches nothing in the
     * config as it stands: the id was crafted, or a branch or quest left the config between the
     * menu being pushed and the click, since {@code claim} reads the config live and an admin can
     * reload it under a menu that is already open. Both get one generic notice, because neither
     * cause is anything the player can see or act on, and the result itself stays in the log line
     * {@code QuestService#reject} already writes for every refusal.
     */
    private void reportRefusal(SimulatorPlayer simulatorPlayer, QuestService.ClaimResult result) {
        switch (result) {
            case BRANCH_LOCKED -> NotificationService.fail(simulatorPlayer, SimulatorI18n.QUEST_CLAIM_BRANCH_LOCKED);
            case ALREADY_ACCEPTED -> NotificationService.fail(simulatorPlayer, SimulatorI18n.QUEST_CLAIM_ALREADY_ACCEPTED);
            // A quest can name several parents, so the copy asks for the prerequisites rather than
            // for a single previous quest. Which one blocks goes unnamed: this holds no quest data.
            case PARENT_INCOMPLETE -> NotificationService.fail(simulatorPlayer, SimulatorI18n.QUEST_CLAIM_PARENT_INCOMPLETE);
            case UNKNOWN_BRANCH, NOT_IN_BRANCH -> NotificationService.fail(simulatorPlayer, SimulatorI18n.QUEST_CLAIM_UNAVAILABLE);
            case ACCEPTED -> {
                // Not a refusal. The caller has already branched on it.
            }
            // Raised rather than left silent, because only a switch expression has to be exhaustive:
            // a new ClaimResult would otherwise match no arm and the player would be told nothing,
            // which is the one outcome a decision record must not fail silently into. The dispatcher
            // catches Throwable and logs it, so this surfaces instead of reaching the player.
            default -> throw new IllegalStateException(
                    "Unhandled quest claim result: %s. Teach ClaimQuestPayloadListener#reportRefusal about it."
                            .formatted(result));
        }
    }
}
