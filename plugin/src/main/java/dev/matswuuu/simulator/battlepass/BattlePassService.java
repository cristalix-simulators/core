package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.requriement.RequirementService;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class BattlePassService {

    private final RequirementService requirementService;
    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassService(RequirementService requirementService,
                             ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.requirementService = requirementService;
        this.battlePassConfig = battlePassConfig;
    }

    public int getMaxLevel() {
        return battlePassConfig.get().getLevels().size();
    }

    public BattlePassLevel getLevel(int level) {
        return battlePassConfig.get().getLevels().get(level - 1);
    }

    private long resolvePeriodStart(ZonedDateTime now, Duration updateInterval) {
        ZoneId updateZone = battlePassConfig.get().getUpdateZone();
        ZonedDateTime startOfDay = now.toLocalDate().atStartOfDay(updateZone);
        long startOfDayMillis = startOfDay.toInstant().toEpochMilli();
        long elapsedMillis = now.toInstant().toEpochMilli() - startOfDayMillis;
        long intervalMillis = updateInterval.toMillis();
        long periods = elapsedMillis / intervalMillis;
        return startOfDayMillis + periods * intervalMillis;
    }

    public long getNextQuestsUpdate(Duration updateInterval) {
        if (updateInterval == null || updateInterval.isNegative() || updateInterval.isZero()) {
            return 0;
        }

        ZoneId updateZone = battlePassConfig.get().getUpdateZone();
        ZonedDateTime now = ZonedDateTime.now(updateZone);
        long previousUpdate = resolvePeriodStart(now, updateInterval);
        long nowMillis = now.toInstant().toEpochMilli();
        if (nowMillis == previousUpdate) {
            return nowMillis;
        }
        return previousUpdate + updateInterval.toMillis();
    }

    public long getPreviousQuestsUpdate(Duration updateInterval) {
        if (updateInterval == null || updateInterval.isNegative() || updateInterval.isZero()) {
            return 0;
        }

        ZoneId updateZone = battlePassConfig.get().getUpdateZone();
        return resolvePeriodStart(ZonedDateTime.now(updateZone), updateInterval);
    }

}
