package dev.matswuuu.simulator.player.persistence;

import dev.matswuuu.simulator.achievement.persistent.PlayerAchievementStoreDocument;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.battlepass.persistent.PlayerBattlePassStoreDocument;
import dev.matswuuu.simulator.guide.persistent.GuideStateDocument;
import dev.matswuuu.simulator.lootbox.persistent.PlayerLootBoxStoreDocument;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.persistent.PlayerQuestStoreDocument;
import dev.matswuuu.simulator.rebirth.persistent.PlayerRebirthStoreDocument;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import dev.matswuuu.simulator.shop.persistent.PlayerShopStoreDocument;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public abstract class SimulatorPlayerDocument<T extends SimulatorPlayer> {

    private UUID id;
    private Map<String, Integer> purchasedDonate = new HashMap<>();
    private Map<String, BigNumber> statistics = new HashMap<>();
    private PlayerLootBoxStoreDocument lootBoxStore;
    private PlayerInventoryDocument inventory;
    private PlayerSettingsDocument<?> settings;
    private PlayerRebirthStoreDocument rebirthStore;
    private PlayerQuestStoreDocument questStore;
    private PlayerShopStoreDocument shopStore;
    private PlayerBattlePassStoreDocument battlePassStore;
    private GuideStateDocument guideState;
    private PlayerAchievementStoreDocument achievementStore;
    private long vipEndTime;
    private long lastJoinTime;

    protected abstract T createPlayer(UUID playerId);

    protected abstract PlayerSettingsDocument<?> createSettings();

    public void write(T simulatorPlayer) {
        setId(simulatorPlayer.getId());
        setInventory(PlayerInventoryDocument.from(simulatorPlayer.getInventory()));
        setPurchasedDonate(simulatorPlayer.getPurchasedDonate());
        setStatistics(simulatorPlayer.getStatistics());
        setLootBoxStore(PlayerLootBoxStoreDocument.from(simulatorPlayer.getLootBoxStore()));
        setSettings(createSettings().write(simulatorPlayer.getSettings()));
        setRebirthStore(PlayerRebirthStoreDocument.from(simulatorPlayer.getRebirthStore()));
        setQuestStore(PlayerQuestStoreDocument.from(simulatorPlayer.getQuestStore()));
        setShopStore(PlayerShopStoreDocument.from(simulatorPlayer.getShopStore()));
        setBattlePassStore(PlayerBattlePassStoreDocument.from(simulatorPlayer.getBattlePassStore()));
        setGuideState(GuideStateDocument.from(simulatorPlayer.getGuideState()));
        setAchievementStore(PlayerAchievementStoreDocument.from(simulatorPlayer.getAchievementStore()));
        setVipEndTime(simulatorPlayer.getVipEndTime());
        setLastJoinTime(simulatorPlayer.getLastJoinTime());
    }

    public T read() {
        T simulatorPlayer = createPlayer(id);
        if (inventory != null) {
            simulatorPlayer.setInventory(PlayerInventoryDocument.to(simulatorPlayer, inventory));
        }
        if (settings != null) {
            simulatorPlayer.setSettings(settings.read(simulatorPlayer));
        }

        simulatorPlayer.setPurchasedDonate(purchasedDonate);
        simulatorPlayer.setStatistics(statistics);
        if (lootBoxStore != null) {
            simulatorPlayer.setLootBoxStore(PlayerLootBoxStoreDocument.to(lootBoxStore));
        }
        if (rebirthStore != null) {
            simulatorPlayer.setRebirthStore(PlayerRebirthStoreDocument.to(rebirthStore));
        }
        if (questStore != null) {
            simulatorPlayer.setQuestStore(PlayerQuestStoreDocument.to(questStore));
        }
        if (shopStore != null) {
            simulatorPlayer.setShopStore(PlayerShopStoreDocument.to(shopStore));
        }
        if (battlePassStore != null) {
            simulatorPlayer.setBattlePassStore(PlayerBattlePassStoreDocument.to(battlePassStore));
        }
        if (guideState != null) {
            simulatorPlayer.setGuideState(GuideStateDocument.to(guideState));
        }
        if (achievementStore != null) {
            simulatorPlayer.setAchievementStore(PlayerAchievementStoreDocument.to(achievementStore));
        }

        simulatorPlayer.getInventory().getItems(Aura.class).stream()
                .filter(Aura::isSelected)
                .findFirst()
                .ifPresent(aura -> simulatorPlayer.setActiveAuraId(aura.getId()));
        Set<UUID> petIds = simulatorPlayer.getInventory().getItems(Pet.class).stream()
                .filter(Pet::isSelected)
                .map(Pet::getId)
                .collect(Collectors.toSet());
        simulatorPlayer.setActivePetIds(petIds);

        simulatorPlayer.setVipEndTime(vipEndTime);
        simulatorPlayer.setLastJoinTime(lastJoinTime);

        return simulatorPlayer;
    }

}
