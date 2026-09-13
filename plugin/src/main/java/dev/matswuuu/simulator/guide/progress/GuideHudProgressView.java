package dev.matswuuu.simulator.guide.progress;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.payload.GuideHudPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.Description;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class GuideHudProgressView implements ProgressView {

    private final RequirementService requirementService;
    private final MessageService messageService;
    private final Cache<Integer, String> lastSentByPlayer = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    public GuideHudProgressView(RequirementService requirementService,
                                MessageService messageService) {
        this.requirementService = requirementService;
        this.messageService = messageService;
    }

    @Override
    public void updateStageProgress(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        List<GuideHudPayload.Content> contents = stage.getRequirements().stream()
                .map(requirement -> toContent(simulatorPlayer, requirement))
                .toList();

        GuideHudPayload payload = new GuideHudPayload(
                true,
                stage.getDisplayName(),
                "",
                "Все шаги [%bind:Гайд%]",
                contents
        );
        sendIfChanged(simulatorPlayer, payload);
    }

    private GuideHudPayload.Content toContent(SimulatorPlayer simulatorPlayer,
                                              Requirement requirement) {
        Description description = requirementService.getDescription(simulatorPlayer, requirement);
        int required = Math.max(1, requirementService.getRequired(simulatorPlayer, requirement).toInt());
        int completed = Math.max(0, requirementService.getCompleted(simulatorPlayer, requirement).toInt());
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
        String signature = getSignature(payload);
        if (signature.equals(lastSentByPlayer.getIfPresent(entityId))) {
            return;
        }
        lastSentByPlayer.put(entityId, signature);
        messageService.send(simulatorPlayer.getPlayer(), GuideHudPayload.CHANNEL, payload);
    }

    private String getSignature(GuideHudPayload payload) {
        StringBuilder builder = new StringBuilder()
                .append(payload.isVisible()).append('|')
                .append(payload.getHeader()).append('|')
                .append(payload.getDescription()).append('|')
                .append(payload.getFooter()).append('|');
        if (payload.getContents() != null) {
            for (GuideHudPayload.Content content : payload.getContents()) {
                builder.append(content.getText()).append('|')
                        .append(content.getRequired()).append('|')
                        .append(content.getCompleted()).append('|')
                        .append(content.getType()).append(';');
            }
        }
        return builder.toString();
    }

}
