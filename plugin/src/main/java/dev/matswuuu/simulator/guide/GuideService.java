package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.progress.ProgressView;
import dev.matswuuu.simulator.guide.requirement.TalkWithNpcRequirement;
import dev.matswuuu.simulator.guide.requirement.handler.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.reward.RewardService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import gg.cristalix.wada.common.world.IWorldObjectManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class GuideService {

    private final RequirementService requirementRegistry;
    private final ConfigSupplier<GuideConfig> guideConfig;
    private final ProgressView progressView;
    private final RewardService rewardService;
    private final List<GuideStageHandler<SimulatorPlayer>> stageHandlers = new ArrayList<>();

    public GuideService(RequirementService requirementRegistry,
                        ConfigSupplier<GuideConfig> guideConfig,
                        ProgressView progressView,
                        RewardService rewardService) {
        this.requirementRegistry = requirementRegistry;
        this.guideConfig = guideConfig;
        this.progressView = progressView;
        this.rewardService = rewardService;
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
        Set<String> completedStageIds = new HashSet<>(simulatorPlayer.getGuideState().getCompletedStageIds());
        GuideState guideState = new GuideState();
        guideState.setCompletedStageIds(completedStageIds);
        simulatorPlayer.setGuideState(guideState);
        nextStage(simulatorPlayer);
        hideHiddenObjects(simulatorPlayer);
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
        skippedState.setCompletedStageIds(new HashSet<>(guideState.getCompletedStageIds()));
        skippedState.setSkipped(true);
        simulatorPlayer.setGuideState(skippedState);
        progressView.hideProgress(simulatorPlayer);
        showHiddenObjects(simulatorPlayer);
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
                GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
                boolean completed = stage.getRequirements().stream()
                        .allMatch(requirement -> requirementRegistry.isRequirementCompleted(context, requirement));
                if (!completed) {
                    return;
                }
                if (!guideState.isStageCompleted(currentStageId)) {
                    rewardService.reward(stage, simulatorPlayer);
                    guideState.markStageCompleted(currentStageId);
                    for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
                        stageHandler.onStageFinished(simulatorPlayer, stage);
                    }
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
            progressView.hideProgress(simulatorPlayer);
            showHiddenObjects(simulatorPlayer);
            return;
        }

        GuideStage nextStage = stages.get(nextIndex);
        guideState.setCurrentStageId(nextStage.getId());
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onStageStarted(simulatorPlayer, nextStage);
        }
    }

    public void showCurrentStage(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        if (guideState.isSkipped()) {
            showHiddenObjects(simulatorPlayer);
            return;
        }
        if (isGuideCompleted(simulatorPlayer)) {
            progressView.hideProgress(simulatorPlayer);
            showHiddenObjects(simulatorPlayer);
            return;
        }
        if (guideState.getCurrentStageId() == null) {
            startGuide(simulatorPlayer);
            return;
        }
        updateStageProgress(simulatorPlayer);
        hideHiddenObjects(simulatorPlayer);
        getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
                stageHandler.onStageStarted(simulatorPlayer, stage);
            }
        });
    }

    private void updateStageProgress(SimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.isModsLoaded()) return;

        if (isGuideCompleted(simulatorPlayer)) {
            progressView.hideProgress(simulatorPlayer);
            return;
        }

        GuideState guideState = simulatorPlayer.getGuideState();
        getStage(guideState.getCurrentStageId())
                .ifPresent(stage -> progressView.updateStageProgress(simulatorPlayer, stage));
    }

    public void updateAllProgress() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer.getGuideState().isSkipped()) {
                continue;
            }

            updateStageProgress(simulatorPlayer);
            if (simulatorPlayer.getGuideState().getCurrentStageId() != null) {
                nextStage(simulatorPlayer);
            }
        }
    }

    private boolean isGuideCompleted(SimulatorPlayer simulatorPlayer) {
        List<GuideStage> stages = guideConfig.get().getStages();
        if (stages.isEmpty()) {
            return false;
        }
        return stages.stream().allMatch(stage -> {
            GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
            return stage.getRequirements().stream().allMatch(requirement ->
                    requirementRegistry.isRequirementCompleted(context, requirement));
        });
    }

    private boolean isGuideActive(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        return guideState != null
                && !guideState.isSkipped()
                && guideState.getCurrentStageId() != null
                && !isGuideCompleted(simulatorPlayer);
    }

    private Set<AbstractWorldObject> resolveHiddenObjects() {
        IWorldObjectManager worldObjectManager = Wada.get().getWorldObjectManager();
        return guideConfig.get().getHiddenObjectIds().stream()
                .map(worldObjectManager::findObjectByKey)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private void hideHiddenObjects(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        for (AbstractWorldObject object : resolveHiddenObjects()) {
            ensureAllowlistMode(object, player);
            object.removeWhoCanView(List.of(player));
        }
    }

    private void showHiddenObjects(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        for (AbstractWorldObject object : resolveHiddenObjects()) {
            if (!object.isVisibleWhenEmpty()) {
                object.addWhoCanView(List.of(player));
            }
        }
    }

    private void ensureAllowlistMode(AbstractWorldObject object, Player exclude) {
        if (!object.isVisibleWhenEmpty()) {
            return;
        }
        object.setVisibleWhenEmpty(false);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(exclude.getUniqueId())) {
                continue;
            }
            SimulatorPlayer viewer = online.getBungeePlayer();
            if (isGuideActive(viewer)) {
                continue;
            }
            object.addWhoCanView(List.of(online));
        }
    }

}
