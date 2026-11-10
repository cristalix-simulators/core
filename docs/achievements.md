# Achievements

Progress is driven by the simulator requirement system and reported to the Cristalix achievement
service (`IAchievementService`). Code: `plugin/src/main/java/dev/matswuuu/simulator/achievement`.
Config: `simulator.achievement` (e.g. `configs/alien/achievement.yml`).

## How it works

- Each entry in `simulator.achievement.achievements` binds a catalog key to a `Requirement`.
- Progress-backed requirements are credited into the player document (`achievementStore`). Every core
  requirement handler and listener has the achievement delegate. Simulators must add
  `AchievementRequirementContext.HANDLER` and `achievementRequirementDelegateListener` to their own
  handlers and listeners, next to the quest, guide and battle pass delegates.
- State-derived requirements (`resource`, `rebirth`, `world`) are read live.
- Every `syncIntervalSeconds` the plugin sends what changed in one transaction per player:
  - `METRIC` → `setMetric(key, total)`; the requirement target should equal the catalog `maxValue`.
  - `BOOLEAN` → `markBoolean(key)` once the requirement is completed.
  - `ACHIEVEMENT` → `completeAchievement(key)` once the requirement is completed.
- Progress starts from zero when the feature is enabled; earlier activity is not backfilled.

## Environment

`environment` in the config wins; otherwise `ACHIEVEMENTS_ENV` is used (set it to `staging` on test
servers). The service is registered on startup, so the environment is read once.

## Catalog draft for alien-simulator (`global-achievement` repo)

The catalog must contain every configured key before `enabled: true`.

```yaml
metrics:
    simulator.alien.eggs.placed:
        minValue: 0
        maxValue: 100000
    simulator.alien.aliens.grown:
        minValue: 0
        maxValue: 100000
    simulator.alien.aliens.merged:
        minValue: 0
        maxValue: 50000
    simulator.alien.ores.mined:
        minValue: 0
        maxValue: 1000000
    simulator.alien.ores.recycled:
        minValue: 0
        maxValue: 1000000
    simulator.alien.evolites.applied:
        minValue: 0
        maxValue: 10000
    simulator.alien.rebirth.level:
        minValue: 0
        maxValue: 100

achievements:
    simulator.alien.eggs.place100:
        metrics:
          - simulator.alien.eggs.placed
        metricsToTrigger: 100
        rewardPoints: 10
    simulator.alien.eggs.place1000:
        nextLevelOf: simulator.alien.eggs.place100
        metrics:
          - simulator.alien.eggs.placed
        metricsToTrigger: 1000
        rewardPoints: 20
    simulator.alien.ores.mine1000:
        metrics:
          - simulator.alien.ores.mined
        metricsToTrigger: 1000
        rewardPoints: 10
    simulator.alien.rebirth.reach10:
        metrics:
          - simulator.alien.rebirth.level
        metricsToTrigger: 10
        rewardPoints: 25
    simulator.root.first-lootbox:
        rewardPoints: 5
```
