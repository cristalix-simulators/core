package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.game.GameObject;

import java.util.Set;
import java.util.function.Predicate;

public class TypeInventoryLoadFilter implements InventoryLoadFilter {

    @Override
    public Predicate<GameObject> create(InventoryLoadStrategy strategy) {
        Set<String> types = strategy.getTypes();
        if (types.isEmpty()) {
            return item -> true;
        }
        return item -> types.contains(GameObject.REGISTRY.getSubtype(item.getClass()));
    }

}
