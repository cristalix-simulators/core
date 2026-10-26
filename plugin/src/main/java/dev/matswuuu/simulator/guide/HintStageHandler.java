package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import dev.matswuuu.simulator.tutorial.hint.TutorialHintService;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shows {@link GuideRequirement#getHints()} of the current stage until the requirement is completed.
 */
@Slf4j
public class HintStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final TutorialHintService hintService;
    private final RequirementService requirementService;
    /**
     * Hints sent to the client, by requirement id. The hint instances are kept so they can be hidden after a config reload.
     */
    private final Map<UUID, Map<String, List<Hint>>> shownHintsByPlayer = new HashMap<>();

    public HintStageHandler(TutorialHintService hintService,
                            RequirementService requirementService) {
        this.hintService = hintService;
        this.requirementService = requirementService;
    }

    @Override
    public void onStageStarted(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        hideHints(simulatorPlayer);

        Map<String, List<Hint>> shownHints = new HashMap<>();
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        for (GuideRequirement requirement : stage.getRequirements()) {
            List<Hint> hints = requirement.getHints();
            if (hints == null || hints.isEmpty()
                    || requirementService.isRequirementCompleted(context, requirement.getRequirement())) {
                continue;
            }

            for (Hint hint : hints) {
                hintService.showHint(simulatorPlayer, hint);
            }
            shownHints.put(requirement.getRequirement().getId(), hints);
        }
        if (!shownHints.isEmpty()) {
            shownHintsByPlayer.put(simulatorPlayer.getId(), shownHints);
        }
    }

    @Override
    public void onStageUpdated(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Map<String, List<Hint>> shownHints = shownHintsByPlayer.get(simulatorPlayer.getId());
        if (shownHints == null) return;

        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        for (GuideRequirement requirement : stage.getRequirements()) {
            String requirementId = requirement.getRequirement().getId();
            if (!shownHints.containsKey(requirementId)
                    || !requirementService.isRequirementCompleted(context, requirement.getRequirement())) {
                continue;
            }
            for (Hint hint : shownHints.remove(requirementId)) {
                hintService.hideHint(simulatorPlayer, hint);
            }
        }
        if (shownHints.isEmpty()) {
            shownHintsByPlayer.remove(simulatorPlayer.getId());
        }
    }

    @Override
    public void onStageFinished(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        hideHints(simulatorPlayer);
    }

    @Override
    public void onPlayerQuit(SimulatorPlayer simulatorPlayer) {
        shownHintsByPlayer.remove(simulatorPlayer.getId());
    }

    private void hideHints(SimulatorPlayer simulatorPlayer) {
        Map<String, List<Hint>> shownHints = shownHintsByPlayer.remove(simulatorPlayer.getId());
        if (shownHints == null) return;

        for (List<Hint> hints : shownHints.values()) {
            for (Hint hint : hints) {
                hintService.hideHint(simulatorPlayer, hint);
            }
        }
    }

}
