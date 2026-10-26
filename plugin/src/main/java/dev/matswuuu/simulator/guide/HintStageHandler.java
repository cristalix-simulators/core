package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import dev.matswuuu.simulator.tutorial.hint.TutorialHintService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shows {@link GuideRequirement#getHints()} while the requirement is the current guide requirement.
 */
public class HintStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final TutorialHintService hintService;
    /**
     * Hints sent to the client. The hint instances are kept so they can be hidden after a config reload.
     */
    private final Map<UUID, List<Hint>> shownHintsByPlayer = new HashMap<>();

    public HintStageHandler(TutorialHintService hintService) {
        this.hintService = hintService;
    }

    @Override
    public void onRequirementStarted(SimulatorPlayer simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
        hideHints(simulatorPlayer);

        List<Hint> hints = requirement.getHints();
        if (hints == null || hints.isEmpty()) return;

        for (Hint hint : hints) {
            hintService.showHint(simulatorPlayer, hint);
        }
        shownHintsByPlayer.put(simulatorPlayer.getId(), hints);
    }

    @Override
    public void onRequirementFinished(SimulatorPlayer simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
        hideHints(simulatorPlayer);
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
        List<Hint> shownHints = shownHintsByPlayer.remove(simulatorPlayer.getId());
        if (shownHints == null) return;

        for (Hint hint : shownHints) {
            hintService.hideHint(simulatorPlayer, hint);
        }
    }

}
