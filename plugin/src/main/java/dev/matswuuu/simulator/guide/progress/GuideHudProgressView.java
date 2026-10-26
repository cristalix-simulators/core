package dev.matswuuu.simulator.guide.progress;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.GuideProgressService;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.payload.GuideHudPayload;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementData;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class GuideHudProgressView implements ProgressView {

    private final GuideProgressService progressService;
    private final MessageService messageService;
    private final Cache<Integer, Integer> lastSentByPlayer = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    public GuideHudProgressView(GuideProgressService progressService,
                                MessageService messageService) {
        this.progressService = progressService;
        this.messageService = messageService;
    }

    @Override
    public void updateStageProgress(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        List<GuideHudPayload.Content> contents = progressService.getRequirementsData(simulatorPlayer, stage).stream()
                .map(this::toContent)
                .toList();

        GuideHudPayload payload = new GuideHudPayload(
                true,
                stage.getDisplayName(),
                "",
                SimulatorI18n.of(SimulatorI18n.GUIDE_HUD_FOOTER),
                contents
        );
        sendIfChanged(simulatorPlayer, payload);
    }

    private GuideHudPayload.Content toContent(RequirementData data) {
        int required = Math.max(1, data.getRequired().toInt());
        int completed = Math.max(0, data.getCompleted().toInt());
        int type = required > 1 ? 0 : 1;
        return new GuideHudPayload.Content(data.getDescription().getDisplayName(), required, completed, type);
    }

    @Override
    public void hideProgress(SimulatorPlayer simulatorPlayer) {
        GuideHudPayload payload = new GuideHudPayload();
        payload.setVisible(false);
        sendIfChanged(simulatorPlayer, payload);
    }

    private void sendIfChanged(SimulatorPlayer simulatorPlayer, GuideHudPayload payload) {
        // Store by entity id because if player leaves and rejoins update is not sent
        int entityId = simulatorPlayer.getPlayer().getEntityId();
        int hash = payload.hashCode();
        Integer old = lastSentByPlayer.getIfPresent(entityId);
        if (old != null && hash == old) {
            return;
        }
        lastSentByPlayer.put(entityId, hash);
        messageService.send(simulatorPlayer.getPlayer(), GuideHudPayload.CHANNEL, payload);
    }

}
