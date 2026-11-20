package dev.matswuuu.simulator.achievement.config;

/**
 * How the progress of an {@link AchievementDefinition} is reported to the Cristalix achievement service.
 */
public enum AchievementType {

    /**
     * A numeric metric. The accumulated requirement progress is sent with {@code setMetric} as the
     * total, so the remote counter follows the local one and never needs incrementing.
     */
    METRIC,

    /**
     * A yes/no metric. Sent with {@code markBoolean} once the requirement is completed.
     */
    BOOLEAN,

    /**
     * An achievement without a metric. Granted with {@code completeAchievement} once the
     * requirement is completed.
     */
    ACHIEVEMENT

}
