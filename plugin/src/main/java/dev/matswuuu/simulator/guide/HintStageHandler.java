package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import dev.matswuuu.simulator.tutorial.hint.TutorialHintService;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Shows {@link GuideRequirement#getHint()} of the current stage until the requirement is completed.
 */
@Slf4j
public class HintStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final TutorialHintService hintService;
    private final RequirementService requirementService;
    /**
     * Hints sent to the client, by requirement id. The hint instance is kept so it can be hidden after a config reload.
     */
    private final Map<UUID, Map<String, Hint>> shownHintsByPlayer = new HashMap<>();

    public HintStageHandler(TutorialHintService hintService,
                            RequirementService requirementService) {
        this.hintService = hintService;
        this.requirementService = requirementService;
    }

    @Override
    public void onStageStarted(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        hideHints(simulatorPlayer);

        Map<String, Hint> shownHints = new HashMap<>();
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        for (GuideRequirement requirement : stage.getRequirements()) {
            Hint hint = requirement.getHint();
            if (hint == null || requirementService.isRequirementCompleted(context, requirement.getRequirement())) {
                continue;
            }

            hintService.showHint(simulatorPlayer, hint);
            shownHints.put(requirement.getRequirement().getId(), hint);
        }
        if (!shownHints.isEmpty()) {
            shownHintsByPlayer.put(simulatorPlayer.getId(), shownHints);
        }
    }

    @Override
    public void onStageUpdated(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Map<String, Hint> shownHints = shownHintsByPlayer.get(simulatorPlayer.getId());
        if (shownHints == null) return;

        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        for (GuideRequirement requirement : stage.getRequirements()) {
            String requirementId = requirement.getRequirement().getId();
            if (!shownHints.containsKey(requirementId)
                    || !requirementService.isRequirementCompleted(context, requirement.getRequirement())) {
                continue;
            }
            hintService.hideHint(simulatorPlayer, shownHints.remove(requirementId));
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
        Map<String, Hint> shownHints = shownHintsByPlayer.remove(simulatorPlayer.getId());
        if (shownHints == null) return;

        for (Hint hint : shownHints.values()) {
            hintService.hideHint(simulatorPlayer, hint);
        }
    }

}
