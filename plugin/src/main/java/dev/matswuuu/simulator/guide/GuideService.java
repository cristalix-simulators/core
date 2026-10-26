package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.config.GuideTransition;
import dev.matswuuu.simulator.guide.progress.ProgressView;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.reward.RewardService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import gg.cristalix.wada.common.world.IWorldObjectManager;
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
        validateGraph(guideConfig.get());
        guideConfig.onReload(this::validateGraph);
    }

    public void registerStageHandler(GuideStageHandler<SimulatorPlayer> stageHandler) {
        stageHandlers.add(stageHandler);
    }

    public void removePlayer(SimulatorPlayer simulatorPlayer) {
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onPlayerQuit(simulatorPlayer);
        }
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
        enterStage(simulatorPlayer, getStartStage());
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

    /**
     * Moves the player along the stage graph if the current stage is completed.
     *
     * <p>The next stage is the target of the first transition whose requirements are completed. If the
     * stage has transitions but none of them is available yet, the player stays on the current stage
     * and the transitions are checked again on the next update. A stage without transitions finishes
     * the guide.
     */
    public void nextStage(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        String currentStageId = guideState.getCurrentStageId();
        if (currentStageId == null) {
            enterStage(simulatorPlayer, getStartStage());
            return;
        }

        Optional<GuideStage> currentStage = getStage(currentStageId);
        if (currentStage.isEmpty()) {
            log.warn("Current guide stage is not configured, restarting guide. playerId={}, stageId={}",
                    simulatorPlayer.getId(), currentStageId);
            enterStage(simulatorPlayer, getStartStage());
            return;
        }

        GuideStage stage = currentStage.get();
        if (!isStageCompleted(simulatorPlayer, stage)) {
            return;
        }

        List<GuideTransition> transitions = stage.getNext();
        Optional<GuideStage> nextStage = resolveNextStage(simulatorPlayer, transitions);
        if (nextStage.isEmpty() && !transitions.isEmpty()) {
            return;
        }

        finishStage(simulatorPlayer, stage);
        nextStage.ifPresentOrElse(
                next -> enterStage(simulatorPlayer, next),
                () -> completeGuide(simulatorPlayer)
        );
    }

    private boolean isStageCompleted(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        return stage.getRequirements().stream()
                .allMatch(requirement -> requirementRegistry.isRequirementCompleted(context, requirement.getRequirement()));
    }

    private Optional<GuideStage> resolveNextStage(SimulatorPlayer simulatorPlayer,
                                                  List<GuideTransition> transitions) {
        for (GuideTransition transition : transitions) {
            Optional<GuideStage> target = getStage(transition.getStage());
            if (target.isEmpty()) {
                continue;
            }
            GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, target.get());
            boolean available = transition.getRequirements().stream()
                    .allMatch(requirement -> requirementRegistry.isRequirementCompleted(context, requirement));
            if (available) {
                return target;
            }
        }
        return Optional.empty();
    }

    private void finishStage(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        GuideState guideState = simulatorPlayer.getGuideState();
        if (!guideState.isStageCompleted(stage.getId())) {
            rewardService.reward(stage, simulatorPlayer);
            guideState.markStageCompleted(stage.getId());
        }
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onStageFinished(simulatorPlayer, stage);
        }
    }

    private void enterStage(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        GuideState guideState = simulatorPlayer.getGuideState();
        guideState.setCurrentStageId(stage.getId());
        // A stage may be entered again when the graph loops back, so it has to start from scratch
        for (GuideRequirement requirement : stage.getRequirements()) {
            guideState.resetProgress(requirement.getRequirement().getId());
        }
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onStageStarted(simulatorPlayer, stage);
        }
    }

    private void completeGuide(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        guideState.setCompleted(true);
        guideState.setCurrentStageId(null);
        progressView.hideProgress(simulatorPlayer);
        showHiddenObjects(simulatorPlayer);
    }

    private GuideStage getStartStage() {
        GuideConfig config = guideConfig.get();
        return getStage(config.getStartStage())
                .orElseThrow(() -> new IllegalStateException(
                        "Guide start stage is not configured. startStage=%s".formatted(config.getStartStage())));
    }

    private void validateGraph(GuideConfig config) {
        Set<String> stageIds = new HashSet<>();
        for (GuideStage stage : config.getStages()) {
            if (!stageIds.add(stage.getId())) {
                throw new IllegalStateException("Guide stage id is duplicated. stageId=%s".formatted(stage.getId()));
            }
        }
        if (!stageIds.contains(config.getStartStage())) {
            throw new IllegalStateException(
                    "Guide start stage is not configured. startStage=%s".formatted(config.getStartStage()));
        }
        for (GuideStage stage : config.getStages()) {
            for (GuideTransition transition : stage.getNext()) {
                if (!stageIds.contains(transition.getStage())) {
                    throw new IllegalStateException("Guide transition targets unknown stage. stageId=%s, targetStageId=%s"
                            .formatted(stage.getId(), transition.getStage()));
                }
            }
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

        GuideState guideState = simulatorPlayer.getGuideState();
        if (isGuideCompleted(simulatorPlayer)) {
            progressView.hideProgress(simulatorPlayer);
            return;
        }

        getStage(guideState.getCurrentStageId())
                .ifPresent(stage -> progressView.updateStageProgress(simulatorPlayer, stage));
    }

    public void updateAllProgress() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            GuideState guideState = simulatorPlayer.getGuideState();
            if (guideState.isSkipped() || guideState.isCompleted()) {
                continue;
            }

            updateStageProgress(simulatorPlayer);
            if (guideState.getCurrentStageId() != null) {
                getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
                    for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
                        stageHandler.onStageUpdated(simulatorPlayer, stage);
                    }
                });
                nextStage(simulatorPlayer);
            }
        }
    }

    private boolean isGuideCompleted(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        return guideState != null && guideState.isCompleted();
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
