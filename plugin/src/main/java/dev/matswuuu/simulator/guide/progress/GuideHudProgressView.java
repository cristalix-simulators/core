package dev.matswuuu.simulator.guide.progress;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.payload.GuideHudPayload;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.guide.GuideRequirementContext;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class GuideHudProgressView implements ProgressView {

    private final RequirementService requirementService;
    private final MessageService messageService;
    private final Cache<Integer, Integer> lastSentByPlayer = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    public GuideHudProgressView(RequirementService requirementService,
                                MessageService messageService) {
        this.requirementService = requirementService;
        this.messageService = messageService;
    }

    @Override
    public void updateStageProgress(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        List<GuideHudPayload.Content> contents = stage.getRequirements().stream()
                .map(requirement -> toContent(context, requirement.getRequirement()))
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

    private GuideHudPayload.Content toContent(GuideRequirementContext context,
                                              Requirement requirement) {
        RequirementDescription description = requirementService.getDescription(context, requirement);
        int required = Math.max(1, requirementService.getRequired(context, requirement).toInt());
        int completed = Math.max(0, requirementService.getCompleted(context, requirement).toInt());
        int type = required > 1 ? 0 : 1;
        return new GuideHudPayload.Content(description.getDisplayName(), required, completed, type);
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
