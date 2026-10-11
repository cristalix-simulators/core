package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface GuideStageHandler<T extends SimulatorPlayer> {

    void onStageStarted(T simulatorPlayer, GuideStage stage);

    void onStageFinished(T simulatorPlayer, GuideStage stage);

}
