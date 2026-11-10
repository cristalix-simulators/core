package dev.matswuuu.simulator.achievement;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.achievement.config.AchievementConfig;
import dev.matswuuu.simulator.achievement.config.AchievementDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.achivements.IAchievementService;
import ru.cristalix.core.achivements.transaction.AchievementTransaction;

import java.util.*;

/**
 * Bridges the simulator requirement system to the Cristalix achievement service.
 *
 * <p>Requirement listeners credit progress into {@link PlayerAchievementStore} through
 * {@link AchievementRequirementDelegateListener}. {@link #sync()} then reads every definition back through
 * {@link RequirementService}, which also covers state-derived requirements (resource, rebirth, world)
 * that are never credited, and sends whatever changed since the last sync in one transaction per player.
 */
@Slf4j
public class AchievementService {

    private final IAchievementService achievementService;
    private final RequirementService requirementService;
    private final ConfigSupplier<AchievementConfig> achievementConfig;
    private final Set<String> failedKeys = new HashSet<>();

    public AchievementService(IAchievementService achievementService,
                              RequirementService requirementService,
                              ConfigSupplier<AchievementConfig> achievementConfig) {
        this.achievementService = achievementService;
        this.requirementService = requirementService;
        this.achievementConfig = achievementConfig;
        achievementConfig.onReload(_ -> failedKeys.clear());
    }

    public Collection<RequirementContext> getContexts(SimulatorPlayer simulatorPlayer) {
        AchievementConfig config = achievementConfig.get();
        if (!config.isEnabled()) {
            return List.of();
        }

        List<RequirementContext> contexts = new ArrayList<>(config.getAchievements().size());
        for (AchievementDefinition definition : config.getAchievements()) {
            contexts.add(new AchievementRequirementContext(simulatorPlayer, definition));
        }
        return contexts;
    }

    public void sync() {
        AchievementConfig config = achievementConfig.get();
        if (!config.isEnabled()) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) {
                continue;
            }

            sync(simulatorPlayer, config.getAchievements());
        }
    }

    private void sync(SimulatorPlayer simulatorPlayer,
                      List<AchievementDefinition> definitions) {
        Map<String, Integer> synced = simulatorPlayer.getAchievementStore().getSynced();
        Map<String, Integer> pending = new HashMap<>();
        AchievementTransaction transaction = null;

        for (AchievementDefinition definition : definitions) {
            String key = definition.getKey();
            Integer value = resolveValue(simulatorPlayer, definition);
            if (value == null || value <= 0) continue;

            Integer previous = synced.get(key);
            if (previous != null && previous >= value) continue;

            if (transaction == null) {
                transaction = achievementService.transaction(simulatorPlayer.getId());
            }
            switch (definition.getType()) {
                case METRIC -> transaction.setMetric(key, value);
                case BOOLEAN -> transaction.markBoolean(key);
                case ACHIEVEMENT -> transaction.completeAchievement(key);
            }
            synced.put(key, value);
            pending.put(key, value);
        }

        if (transaction == null) {
            return;
        }

        UUID playerId = simulatorPlayer.getId();
        transaction.complete().whenComplete((_, throwable) -> {
            if (throwable == null) return;
            log.warn("Failed to sync achievements. playerId={}, keys={}", playerId, pending.keySet(), throwable);
            // Rolled back only if no newer value was queued meanwhile, so the next sync retries.
            pending.forEach(synced::remove);
        });
    }

    /**
     * @return the value to send, or {@code null} if the definition could not be resolved
     */
    private Integer resolveValue(SimulatorPlayer simulatorPlayer, AchievementDefinition definition) {
        AchievementRequirementContext context = new AchievementRequirementContext(simulatorPlayer, definition);
        try {
            return switch (definition.getType()) {
                case METRIC -> requirementService.getCompleted(context, definition.getRequirement()).floor().toInt();
                case BOOLEAN, ACHIEVEMENT ->
                        requirementService.isRequirementCompleted(context, definition.getRequirement()) ? 1 : 0;
            };
        } catch (RuntimeException e) {
            if (failedKeys.add(definition.getKey())) {
                log.error("Failed to resolve achievement. key={}", definition.getKey(), e);
            }
            return null;
        }
    }

}
