package dev.matswuuu.simulator.battlepass.persistent;

import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.TableUtils;
import lombok.Data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Data
public class PlayerBattlePassStoreDocument {

    private Map<String, Map<String, BigNumber>> questProgress = new HashMap<>();
    private Set<String> claimedRewards = new HashSet<>();
    private int level;
    private int xp;
    private boolean premium;

    public static PlayerBattlePassStoreDocument from(PlayerBattlePassStore store) {
        PlayerBattlePassStoreDocument document = new PlayerBattlePassStoreDocument();
        document.setQuestProgress(TableUtils.toMap(store.getQuestProgress()));
        document.setClaimedRewards(new HashSet<>(store.getClaimedRewards()));
        document.setLevel(store.getLevel());
        document.setXp(store.getXp());
        document.setPremium(store.isPremium());
        return document;
    }

    public static PlayerBattlePassStore to(PlayerBattlePassStoreDocument document) {
        PlayerBattlePassStore store = new PlayerBattlePassStore();
        store.setQuestProgress(TableUtils.toTable(document.getQuestProgress()));
        store.setClaimedRewards(new HashSet<>(document.getClaimedRewards()));
        store.setLevel(document.getLevel());
        store.setXp(document.getXp());
        store.setPremium(document.isPremium());
        return store;
    }

}
