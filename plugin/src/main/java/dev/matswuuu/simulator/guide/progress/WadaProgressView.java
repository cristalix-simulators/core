package dev.matswuuu.simulator.guide.progress;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.requirement.LocationRequirement;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.Description;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.target.common.TargetContent;
import gg.cristalix.wada.component.target.common.TargetDisplay;
import gg.cristalix.wada.component.target.data.TargetType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class WadaProgressView implements ProgressView {

    private final RequirementService requirementRegistry;
    private final Cache<Integer, String> lastSentByPlayer = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    public WadaProgressView(RequirementService requirementRegistry) {
        this.requirementRegistry = requirementRegistry;
    }

    private TargetType getTargetType(Requirement requirement) {
        return switch (requirement) {
            case LocationRequirement _ -> TargetType.FLAG;
            default -> TargetType.SIMPLE;
        };
    }

    @Override
    public void updateStageProgress(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Player player = simulatorPlayer.getPlayer();

        List<TargetContent> contents = new ArrayList<>();
        StringBuilder signature = new StringBuilder(stage.getDisplayName());
        for (Requirement requirement : stage.getRequirements()) {
            Description description = requirementRegistry.getDescription(simulatorPlayer, requirement);
            int maxSteps = requirementRegistry.getRequired(simulatorPlayer, requirement).toInt();
            int currentStep = requirementRegistry.getCompleted(simulatorPlayer, requirement).toInt();

            TargetContent content = TargetContent.builder()
                    .targetType(getTargetType(requirement))
                    .description(description.getDisplayName())
                    .maxSteps(maxSteps)
                    .currentStep(currentStep)
                    .build();
            contents.add(content);
            signature.append(';').append(content.getTargetType())
                    .append('|').append(description.getDisplayName())
                    .append('|').append(currentStep)
                    .append('/').append(maxSteps);
        }

        // Store by entity id because if player leaves and rejoins update is not sent
        int entityId = player.getEntityId();
        String text = signature.toString();
        if (text.equals(lastSentByPlayer.getIfPresent(entityId))) {
            return;
        }
        lastSentByPlayer.put(entityId, text);

        TargetDisplay targetDisplay = TargetDisplay.builder()
                .title(stage.getDisplayName())
                .contents(contents)
                .build();
        Wada.get().getTargetView().show(targetDisplay, player);
    }

    @Override
    public void hideProgress(SimulatorPlayer simulatorPlayer) {
        lastSentByPlayer.invalidate(simulatorPlayer.getId());
        Player player = simulatorPlayer.getPlayer();
        if (player == null) {
            return;
        }
        Wada.get().getTargetView().remove(player);
    }

}
