package dev.matswuuu.simulator.lootbox;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

@Data
public class PlayerLootBoxStore {

    private Multimap<String, String> droppedRewards = HashMultimap.create();
    private Multimap<String, String> bannedRewards = HashMultimap.create();

    public Set<String> getDroppedRewards(String lootBoxId) {
        return Set.copyOf(droppedRewards.get(lootBoxId));
    }

    public Set<String> getBannedRewards(String lootBoxId) {
        return Set.copyOf(bannedRewards.get(lootBoxId));
    }

}
