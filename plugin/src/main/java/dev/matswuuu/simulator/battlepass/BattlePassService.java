package dev.matswuuu.simulator.battlepass;

import com.google.common.collect.Table;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.LogInRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class BattlePassService {

    private static final long UPDATE_CHECK_WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();

    private final ConfigSupplier<BattlePassConfig> battlePassConfig;
    private final ISocketClient socketClient;
    private final IPlayerDataService playerDataService;
    private final RequirementService requirementService;

    public BattlePassService(ConfigSupplier<BattlePassConfig> battlePassConfig,
                             ISocketClient socketClient,
                             IPlayerDataService playerDataService,
                             RequirementService requirementService) {
        this.battlePassConfig = battlePassConfig;
        this.socketClient = socketClient;
        this.playerDataService = playerDataService;
        this.requirementService = requirementService;
        init();
    }

    private void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(TryGiftBattlePassPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(false)
                        .build()
        );
        socketClient.addListener(TryGiftBattlePassPayload.class, (realmId, payload) ->
            MinecraftServer.SERVER.postToMainThread(() -> {
                Player player = Bukkit.getPlayer(payload.getTargetId());
                if (player != null) {
                    SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                    if (simulatorPlayer.getBattlePassStore().isPremium()) {
                        payload.setSucceed(false);
                    } else {
                        simulatorPlayer.getBattlePassStore().setPremium(true);
                        payload.setSucceed(true);
                        log.info("Gave gifted battle pass to online player. playerId={}", payload.getTargetId());
                    }
                } else {
                    payload.setSucceed(false);
                }
                socketClient.forward(realmId, payload);
            })
        );
    }

    public CompletableFuture<Boolean> hasPremium(UUID playerId) {
        Player online = Bukkit.getPlayer(playerId);
        if (online != null) {
            SimulatorPlayer simulatorPlayer = online.getBungeePlayer();
            return CompletableFuture.completedFuture(simulatorPlayer.getBattlePassStore().isPremium());
        }
        return playerDataService.requestReadonlyData(playerId)
                .thenApply(document -> {
                    if (document == null) {
                        return false;
                    }
                    IDocument battlePassStore = document.getDocument("battlePassStore");
                    return battlePassStore != null && battlePassStore.getBoolean("premium", false);
                })
                .exceptionally(ex -> {
                    log.error("Failed to check battle pass premium. playerId={}", playerId, ex);
                    return false;
                });
    }

    public CompletableFuture<Boolean> giftBattlePass(UUID target) {
        TryGiftBattlePassPayload payload = new TryGiftBattlePassPayload(target);
        return socketClient.<TryGiftBattlePassPayload>writeAndAwaitResponse(SimulatorPlugin.NAMESPACE, payload)
                .thenCompose(response -> {
                    if (response.isSucceed()) {
                        return CompletableFuture.completedFuture(true);
                    }
                    return giveOfflinePremium(target);
                })
                .exceptionallyCompose(ex -> {
                    log.error("Failed to gift battle pass over socket, trying offline grant. playerId={}", target, ex);
                    return giveOfflinePremium(target);
                });
    }

    private CompletableFuture<Boolean> giveOfflinePremium(UUID target) {
        return playerDataService.requestReadonlyData(target)
                .thenCompose(document -> {
                    if (document == null) {
                        log.warn("No player data found for gifted battle pass. playerId={}", target);
                        return CompletableFuture.completedFuture(false);
                    }
                    IDocument battlePassStore = document.getDocument("battlePassStore");
                    if (battlePassStore != null && battlePassStore.getBoolean("premium", false)) {
                        log.info("Player already has premium battle pass, gift skipped. playerId={}", target);
                        return CompletableFuture.completedFuture(false);
                    }
                    if (battlePassStore == null) {
                        battlePassStore = document.createInstance();
                        document.put("battlePassStore", battlePassStore);
                    }
                    battlePassStore.put("premium", true);
                    IDocument query = playerDataService.getDatabase().createDocument()
                            .put("id", target.toString());
                    return playerDataService.getDatabase()
                            .upsert(playerDataService.getCollectionName(), query, document)
                            .thenApply(_ -> true);
                })
                .exceptionally(ex -> {
                    log.error("Failed to grant gifted battle pass to offline player. playerId={}", target, ex);
                    return false;
                });
    }

    public int getMaxLevel() {
        return battlePassConfig.get().getLevels().size();
    }

    public BattlePassLevel getLevel(int level) {
        return battlePassConfig.get().getLevels().get(level - 1);
    }

    public BattlePassQuest getQuest(String questId) {
        return battlePassConfig.get().getQuest(questId);
    }

    /**
     * @return the categories whose quests were reset
     */
    public List<BattlePassQuestCategory> resetPlayerQuests(SimulatorPlayer simulatorPlayer) {
        long now = System.currentTimeMillis();

        List<BattlePassQuestCategory> resetCategories = new ArrayList<>();
        Table<String, String, BigNumber> questProgress = simulatorPlayer.getBattlePassStore().getQuestProgress();
        for (BattlePassQuestCategory category : battlePassConfig.get().getQuestCategories()) {
            if (!isTimeToUpdateQuests(category, now)) {
                continue;
            }

            questProgress.row(category.getId()).clear();
            for (BattlePassQuest quest : category.getQuests()) {
                Requirement requirement = quest.getRequirement();
                questProgress.put(category.getId(), requirement.getId(), BigNumber.ZERO);
            }
            resetCategories.add(category);
        }
        return resetCategories;
    }

    /**
     * Resets the due quests of every online player. A player who is online when a category resets
     * counts as logged in for its new period, so its {@link LogInRequirement} quests are credited
     * here; a player who joins later is credited on join instead.
     */
    public void resetAllQuests() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) {
                continue;
            }

            for (BattlePassQuestCategory category : resetPlayerQuests(simulatorPlayer)) {
                creditLogIn(simulatorPlayer, category);
            }
        }
    }

    private void creditLogIn(SimulatorPlayer simulatorPlayer, BattlePassQuestCategory category) {
        for (BattlePassQuest quest : category.getQuests()) {
            requirementService.callListeners(
                    new BattlePassRequirementContext(simulatorPlayer, category, quest),
                    LogInRequirement.class,
                    new RequirementListener.Context(Map.of())
            );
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
