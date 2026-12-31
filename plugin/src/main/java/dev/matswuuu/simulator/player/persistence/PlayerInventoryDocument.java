package dev.matswuuu.simulator.player.persistence;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
@Data
public class PlayerInventoryDocument {

    private Map<String, List<GameObjectDocument<?>>> items = new HashMap<>();

    public static PlayerInventoryDocument from(SimulatorPlayerInventory inventory) {
        PlayerInventoryDocument document = new PlayerInventoryDocument();
        inventory.getItems().entries().forEach(entry -> {
            try {
                document.getItems()
                        .computeIfAbsent(entry.getKey(), _ -> new ArrayList<>())
                        .add(GameObjectDocument.from(entry.getValue()));
            } catch (Exception e) {
                log.error("Failed to save item. itemName={}", entry.getValue().getName());
            }
        });
        return document;
    }

    public static SimulatorPlayerInventory to(SimulatorPlayer simulatorPlayer,
                                              PlayerInventoryDocument document) {
        SimulatorPlayerInventory inventory = simulatorPlayer.createInventory();
        Multimap<String, GameObject> items = ArrayListMultimap.create();
        document.getItems().forEach((section, docs) -> docs.stream()
                .map(GameObjectDocument::to)
                .forEach(item -> items.put(section, item)));
        inventory.setItems(items);
        return inventory;
    }

}
