package dev.matswuuu.simulator.quest.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestMenu;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.quest.payload.QuestClaimPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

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
//        questService.claim(simulatorPlayer, payload.getBranchId(), payload.getQuestId());
        questMenu.open(simulatorPlayer);
    }

}
