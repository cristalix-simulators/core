package dev.matswuuu.simulator.player.persistence;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import lombok.Data;

import java.util.*;

@Data
public class SimulatorPlayerInventoryDocument {

    private Map<String, List<GameObjectDocument<?>>> items = new HashMap<>();

    public static SimulatorPlayerInventoryDocument from(SimulatorPlayerInventory inventory) {
        SimulatorPlayerInventoryDocument document = new SimulatorPlayerInventoryDocument();
        inventory.getItems().entries().forEach(entry ->
                document.getItems().computeIfAbsent(entry.getKey(), _ -> new ArrayList<>())
                        .add(GameObjectDocument.from(entry.getValue())));
        return document;
    }

    public static SimulatorPlayerInventory to(SimulatorPlayer simulatorPlayer,
                                              SimulatorPlayerInventoryDocument document) {
        SimulatorPlayerInventory inventory = simulatorPlayer.createInventory();
        Multimap<String, GameObject> items = ArrayListMultimap.create();
        document.getItems().forEach((section, docs) -> docs.stream()
                .map(GameObjectDocument::to)
                .forEach(item -> items.put(section, item)));
        inventory.setItems(items);
        return inventory;
    }

}
