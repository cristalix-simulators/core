package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.config.GuideTransition;
import dev.matswuuu.simulator.guide.progress.ProgressView;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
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
    private final GuideProgressService progressService;
    private final ConfigSupplier<GuideConfig> guideConfig;
    private final ProgressView progressView;
    private final RewardService rewardService;
    private final List<GuideStageHandler<SimulatorPlayer>> stageHandlers = new ArrayList<>();
    /**
     * Requirement the stage handlers were last started for, by player. Only used to notify the handlers when the
     * resolved current requirement changes, the guide progress itself is never read from here.
     */
    private final Map<UUID, StartedRequirement> startedRequirementByPlayer = new HashMap<>();

    public GuideService(RequirementService requirementRegistry,
                        GuideProgressService progressService,
                        ConfigSupplier<GuideConfig> guideConfig,
                        ProgressView progressView,
                        RewardService rewardService) {
        this.requirementRegistry = requirementRegistry;
        this.progressService = progressService;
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
        startedRequirementByPlayer.remove(simulatorPlayer.getId());
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onPlayerQuit(simulatorPlayer);
        }
    }

    public Optional<GuideStage> getStage(String stageId) {
        return guideConfig.get().getStages().stream()
                .filter(stage -> stage.getId().equals(stageId))
                .findFirst();
    }

    /**
     * Returns the requirement of the current stage the player is working on, the only one that can take progress.
     */
    public Optional<GuideRequirement> getCurrentRequirement(SimulatorPlayer simulatorPlayer) {
        GuideState guideState = simulatorPlayer.getGuideState();
        if (guideState.isSkipped() || guideState.isCompleted() || guideState.getCurrentStageId() == null) {
            return Optional.empty();
        }
        return getStage(guideState.getCurrentStageId())
                .flatMap(stage -> progressService.getCurrentRequirement(simulatorPlayer, stage));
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
            getStage(guideState.getCurrentStageId()).ifPresent(stage -> stopStageHandlers(simulatorPlayer, stage));
        }
        GuideState skippedState = new GuideState();
        skippedState.setCompletedStageIds(new HashSet<>(guideState.getCompletedStageIds()));
        skippedState.setSkipped(true);
        simulatorPlayer.setGuideState(skippedState);
        progressView.hideProgress(simulatorPlayer);
        showHiddenObjects(simulatorPlayer);
    }

    /**
     * Moves the player to the next requirement of the current stage, and along the stage graph once the last
     * requirement is completed.
     *
     * <p>Requirements are completed in config order, so the current requirement is the first one that is not
     * completed, and the stage is completed when there is none. The next stage is the target of the first transition whose requirements are completed. If the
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
        if (updateCurrentRequirement(simulatorPlayer, stage).isPresent()) {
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

    /**
     * Resolves the current requirement of the stage and notifies the stage handlers if it has changed since they
     * were last started.
     *
     * @return the current requirement, empty if every requirement of the stage is completed
     */
    private Optional<GuideRequirement> updateCurrentRequirement(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Optional<GuideRequirement> current = progressService.getCurrentRequirement(simulatorPlayer, stage);
        StartedRequirement started = startedRequirementByPlayer.get(simulatorPlayer.getId());
        // Compared by identity so a config reload starts the reloaded requirement again
        if (started != null && started.requirement() == current.orElse(null)) {
            return current;
        }

        finishStartedRequirement(simulatorPlayer);
        current.ifPresent(requirement -> {
            startedRequirementByPlayer.put(simulatorPlayer.getId(), new StartedRequirement(stage, requirement));
            for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
                stageHandler.onRequirementStarted(simulatorPlayer, stage, requirement);
            }
        });
        return current;
    }

    private void finishStartedRequirement(SimulatorPlayer simulatorPlayer) {
        StartedRequirement started = startedRequirementByPlayer.remove(simulatorPlayer.getId());
        if (started == null) return;

        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onRequirementFinished(simulatorPlayer, started.stage(), started.requirement());
        }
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
            NotificationService.success(simulatorPlayer, SimulatorI18n.GUIDE_STAGE_COMPLETED, stage.getDisplayName());
        }
        stopStageHandlers(simulatorPlayer, stage);
    }

    private void enterStage(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        GuideState guideState = simulatorPlayer.getGuideState();
        guideState.setCurrentStageId(stage.getId());
        // A stage may be entered again when the graph loops back, so it has to start from scratch
        for (GuideRequirement requirement : stage.getRequirements()) {
            guideState.resetProgress(requirement.getRequirement().getId());
        }
        startStageHandlers(simulatorPlayer, stage);
    }

    private void startStageHandlers(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        // Handlers restore their per-session state on start, so the current requirement is started again
        finishStartedRequirement(simulatorPlayer);
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onStageStarted(simulatorPlayer, stage);
        }
        updateCurrentRequirement(simulatorPlayer, stage);
    }

    private void stopStageHandlers(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        finishStartedRequirement(simulatorPlayer);
        for (GuideStageHandler<SimulatorPlayer> stageHandler : stageHandlers) {
            stageHandler.onStageFinished(simulatorPlayer, stage);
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
        getStage(guideState.getCurrentStageId()).ifPresent(stage -> startStageHandlers(simulatorPlayer, stage));
    }

    public void refreshWorldHints(SimulatorPlayer player) {
        for (GuideStageHandler<SimulatorPlayer> handler : stageHandlers) {
            if (handler instanceof HintStageHandler hints) {
                hints.onWorldChanged(player);
            } else if (handler instanceof LocationRequirementStageHandler locations) {
                locations.onUpdate(player, player.getSettings());
            }
        }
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

    private record StartedRequirement(GuideStage stage, GuideRequirement requirement) {

    }

}
