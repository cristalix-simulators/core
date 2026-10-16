package dev.matswuuu.simulator.guide.progress;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.requirement.config.LocationRequirement;
import dev.matswuuu.simulator.requirement.config.OpenLootBoxRequirement;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.target.common.TargetContent;
import gg.cristalix.wada.component.target.common.TargetDisplay;
import gg.cristalix.wada.component.target.data.TargetType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class WadaProgressView implements ProgressView {

    private final RequirementService requirementRegistry;
    private final Cache<Integer, TargetDisplay> lastSentByPlayer = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    public WadaProgressView(RequirementService requirementRegistry) {
        this.requirementRegistry = requirementRegistry;
    }

    private TargetType getTargetType(Requirement requirement) {
        return switch (requirement) {
            case LocationRequirement _, BuyShopProductRequirement _, OpenLootBoxRequirement _, AwakeObjectRequirement _ -> TargetType.FLAG;
            default -> TargetType.SIMPLE;
        };
    }

    private String getContent(TargetDisplay display) {
        StringBuilder builder = new StringBuilder();
        for (TargetContent content : display.getContents()) {
            builder.append(content.getDescription())
                    .append(content.getMaxSteps())
                    .append(content.getCurrentStep());
        }
        return builder.toString();
    }

    @Override
    public void updateStageProgress(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Player player = simulatorPlayer.getPlayer();

        List<TargetContent> contents = new ArrayList<>();
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        for (GuideRequirement guideRequirement : stage.getRequirements()) {
            Requirement requirement = guideRequirement.getRequirement();
            RequirementDescription description = requirementRegistry.getDescription(context, requirement);
            int maxSteps = requirementRegistry.getRequired(context, requirement).toInt();
            int currentStep = requirementRegistry.getCompleted(context, requirement).toInt();

            TargetContent content = TargetContent.builder()
                    .targetType(getTargetType(requirement))
                    .description(description.getDisplayName())
                    .maxSteps(maxSteps)
                    .currentStep(currentStep)
                    .build();
            contents.add(content);
        }

        TargetDisplay targetDisplay = TargetDisplay.builder()
                .title(stage.getDisplayName())
                .contents(contents)
                .build();

        // Store by entity id because if player leaves and rejoins update is not sent
        int entityId = player.getEntityId();
        TargetDisplay oldText = lastSentByPlayer.getIfPresent(entityId);
        if (oldText == null || !getContent(oldText).equals(getContent(targetDisplay))) {
            lastSentByPlayer.put(entityId, targetDisplay);
            Wada.get().getTargetView().show(targetDisplay, player);
        }
    }

    @Override
    public void hideProgress(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        int entityId = player.getEntityId();
        TargetDisplay display = lastSentByPlayer.getIfPresent(entityId);
        if (display != null) {
            lastSentByPlayer.invalidate(entityId);
            Wada.get().getTargetView().remove(display, player);
        }
    }

}
