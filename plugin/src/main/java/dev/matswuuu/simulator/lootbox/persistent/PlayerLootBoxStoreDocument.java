package dev.matswuuu.simulator.lootbox.persistent;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxStore;
import lombok.Data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Data
public class PlayerLootBoxStoreDocument {

    private Map<String, Set<String>> bannedRewards = new HashMap<>();
    private Map<String, Set<String>> droppedRewards = new HashMap<>();

    public static PlayerLootBoxStoreDocument from(PlayerLootBoxStore store) {
        PlayerLootBoxStoreDocument document = new PlayerLootBoxStoreDocument();
        document.setBannedRewards(toMap(store.getBannedRewards()));
        document.setDroppedRewards(toMap(store.getDroppedRewards()));
        return document;
    }

    public static PlayerLootBoxStore to(PlayerLootBoxStoreDocument document) {
        PlayerLootBoxStore store = new PlayerLootBoxStore();
        store.setBannedRewards(toMultimap(document.getBannedRewards()));
        store.setDroppedRewards(toMultimap(document.getDroppedRewards()));
        return store;
    }

    private static Map<String, Set<String>> toMap(Multimap<String, String> multimap) {
        Map<String, Set<String>> map = new HashMap<>();
        multimap.entries().forEach(entry -> map.computeIfAbsent(entry.getKey(), k -> new HashSet<>()).add(entry.getValue()));
        return map;
    }

    private static Multimap<String, String> toMultimap(Map<String, Set<String>> map) {
        Multimap<String, String> multimap = HashMultimap.create();
        map.forEach(multimap::putAll);
        return multimap;
    }

}
