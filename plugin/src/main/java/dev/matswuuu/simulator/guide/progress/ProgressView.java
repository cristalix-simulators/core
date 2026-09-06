package dev.matswuuu.simulator.guide.progress;

import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface ProgressView {

    void updateStageProgress(SimulatorPlayer simulatorPlayer, GuideStage stage);

    void hideProgress(SimulatorPlayer simulatorPlayer);

}
