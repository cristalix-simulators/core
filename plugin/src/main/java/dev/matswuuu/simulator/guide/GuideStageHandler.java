package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;

/**
 * Reacts to the guide lifecycle of a player.
 *
 * <p>A stage starts, then its requirements start and finish one by one in config order, then the stage finishes. At
 * most one requirement is started at a time. When the player joins, the current stage and requirement are started
 * again so per-session state can be restored.
 */
public interface GuideStageHandler<T extends SimulatorPlayer> {

    default void onStageStarted(T simulatorPlayer, GuideStage stage) {
    }

    /**
     * Called when {@code requirement} becomes the requirement the player is working on.
     */
    default void onRequirementStarted(T simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
    }

    /**
     * Called when {@code requirement} is completed or the guide is left while it is the current requirement.
     */
    default void onRequirementFinished(T simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
    }

    /**
     * Called periodically while the stage is active, before the stage completion is checked.
     */
    default void onStageUpdated(T simulatorPlayer, GuideStage stage) {
    }

    default void onStageFinished(T simulatorPlayer, GuideStage stage) {
    }

    /**
     * Called when the player leaves the server, so per-player state can be released.
     */
    default void onPlayerQuit(T simulatorPlayer) {
    }

}
