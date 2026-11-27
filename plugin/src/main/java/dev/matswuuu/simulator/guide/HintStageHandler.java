package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.TutorialHintService;
import dev.matswuuu.simulator.tutorial.hint.WorldHint;

import java.util.ArrayList;
import java.util.Collection;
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
     * Hints sent to the client with the data they were resolved to. The data is kept so the hints can be hidden
     * after a config reload or a world change, when resolving them again would give different data.
     */
    private final Map<UUID, List<ShownHint>> shownHintsByPlayer = new HashMap<>();

    public HintStageHandler(TutorialHintService hintService) {
        this.hintService = hintService;
    }

    @Override
    public void onRequirementStarted(SimulatorPlayer simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
        hideHints(simulatorPlayer);

        List<Hint> hints = requirement.getHints();
        if (hints == null || hints.isEmpty()) return;

        List<ShownHint> shownHints = new ArrayList<>(hints.size());
        for (Hint hint : hints) {
            shownHints.add(new ShownHint(hint, showHint(simulatorPlayer, hint)));
        }
        shownHintsByPlayer.put(simulatorPlayer.getId(), shownHints);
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

    /**
     * Hides the world hints resolved for the previous world and shows the ones available in the current world.
     */
    public void onWorldChanged(SimulatorPlayer simulatorPlayer) {
        List<ShownHint> shownHints = shownHintsByPlayer.get(simulatorPlayer.getId());
        if (shownHints == null) return;

        for (int i = 0; i < shownHints.size(); i++) {
            ShownHint shownHint = shownHints.get(i);
            if (!(shownHint.hint() instanceof WorldHint)) continue;

            hintService.hideHint(simulatorPlayer, shownHint.data());
            shownHints.set(i, new ShownHint(shownHint.hint(), showHint(simulatorPlayer, shownHint.hint())));
        }
    }

    private Collection<? extends HintData> showHint(SimulatorPlayer simulatorPlayer, Hint hint) {
        return hint instanceof WorldHint && simulatorPlayer.isWorldEffectsSuppressed()
                ? List.of()
                : hintService.showHint(simulatorPlayer, hint);
    }

    private void hideHints(SimulatorPlayer simulatorPlayer) {
        List<ShownHint> shownHints = shownHintsByPlayer.remove(simulatorPlayer.getId());
        if (shownHints == null) return;

        for (ShownHint shownHint : shownHints) {
            hintService.hideHint(simulatorPlayer, shownHint.data());
        }
    }

    private record ShownHint(Hint hint, Collection<? extends HintData> data) {
    }

}
