package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.progress.ProgressView;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GuideService {

    private final RequirementService requirementRegistry;
    private final ConfigSupplier<GuideConfig> guideConfig;
    private final ProgressView progressView;
    private final List<GuideStageHandler<SimulatorPlayer>> stageHandlers = new ArrayList<>();

    public GuideService(RequirementService requirementRegistry,
                        ConfigSupplier<GuideConfig> guideConfig,
                        ProgressView progressView) {
        this.requirementRegistry = requirementRegistry;
        this.guideConfig = guideConfig;
        this.progressView = progressView;
    }

    public void registerStageHandler(GuideStageHandler<SimulatorPlayer> stageHandler) {
        stageHandlers.add(stageHandler);
    }

    public Optional<GuideStage> getStage(String stageId) {
        return guideConfig.get().getStages().stream()
                .filter(stage -> stage.getId().equals(stageId))
                .findFirst();
    }

    public void startGuide(SimulatorPlayer simulatorPlayer) {
        simulatorPlayer.setGuideState(new GuideState());
        nextStage(simulatorPlayer);
    }

    public void skipGuide(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        if (guideState.getCurrentStageId() != null) {
            getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
                for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
                    stageHandler.onStageFinished(simulatorPlayer, stage);
                }
            });
        }
        GuideState skippedState = new GuideState();
        skippedState.setSkipped(true);
        simulatorPlayer.setGuideState(skippedState);
        progressView.hideProgress(simulatorPlayer);
    }

    public void nextStage(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        List<GuideStage> stages = guideConfig.get().getStages();

        int currentIndex = -1;
        String currentStageId = guideState.getCurrentStageId();
        if (currentStageId != null) {
            Optional<GuideStage> currentStage = getStage(currentStageId);
            if (currentStage.isPresent()) {
                GuideStage stage = currentStage.get();
                boolean completed = stage.getRequirements().stream()
                        .allMatch(requirement -> requirementRegistry.isRequirementCompleted(simulatorPlayer, requirement));
                if (!completed) {
                    return;
                }
                for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
                    stageHandler.onStageFinished(simulatorPlayer, stage);
                }
            }
            for (int i = 0; i < stages.size(); i++) {
                if (stages.get(i).getId().equals(currentStageId)) {
                    currentIndex = i;
                    break;
                }
            }
        }

        int nextIndex = currentIndex + 1;
        if (nextIndex >= stages.size()) {
            return;
        }

        GuideStage nextStage = stages.get(nextIndex);
        guideState.setCurrentStageId(nextStage.getId());
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onStageStarted(simulatorPlayer, nextStage);
        }
    }

    private void updateStageProgress(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        getStage(guideState.getCurrentStageId()).ifPresent(stage ->
                progressView.updateStageProgress(simulatorPlayer, stage));
    }

    public void updateAllProgress() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer.getGuideState().isSkipped()) {
                continue;
            }
            updateStageProgress(simulatorPlayer);
        }
    }

}
