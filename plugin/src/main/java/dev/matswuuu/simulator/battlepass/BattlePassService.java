package dev.matswuuu.simulator.battlepass;

import com.google.common.collect.Table;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.config.Requirement;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class BattlePassService {

    private static final long UPDATE_CHECK_WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();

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

    public void resetPlayerQuests(SimulatorPlayer simulatorPlayer) {
        long now = System.currentTimeMillis();

        Table<String, String, BigNumber> questProgress = simulatorPlayer.getBattlePassStore().getQuestProgress();
        for (BattlePassQuestCategory category : battlePassConfig.get().getQuestCategories()) {
            if (!isTimeToUpdateQuests(category, now)) {
                return;
            }

            questProgress.row(category.getId()).clear();
            for (BattlePassQuest quest : category.getQuests()) {
                Requirement requirement = quest.getRequirement();
                questProgress.put(category.getId(), requirement.getId(), BigNumber.ZERO.copy());
            }
        }
    }

    public void resetAllQuests() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            resetPlayerQuests(simulatorPlayer);
        }
    }

    private boolean isTimeToUpdateQuests(BattlePassQuestCategory category, long now) {
        Duration updateInterval = category.getUpdateInterval();
        if (updateInterval == null || updateInterval.isNegative() || updateInterval.isZero()) {
            return false;
        }
        return now - getPreviousQuestsUpdate(updateInterval) < UPDATE_CHECK_WINDOW_MILLIS;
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
