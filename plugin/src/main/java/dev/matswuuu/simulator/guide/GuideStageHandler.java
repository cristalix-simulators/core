package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface GuideStageHandler<T extends SimulatorPlayer> {

    void onStageStarted(T simulatorPlayer, GuideStage stage);

    /**
     * Called periodically while the stage is active, before the stage completion is checked.
     */
    default void onStageUpdated(T simulatorPlayer, GuideStage stage) {
    }

    void onStageFinished(T simulatorPlayer, GuideStage stage);

    /**
     * Called when the player leaves the server, so per-player state can be released.
     */
    default void onPlayerQuit(T simulatorPlayer) {
    }

}
