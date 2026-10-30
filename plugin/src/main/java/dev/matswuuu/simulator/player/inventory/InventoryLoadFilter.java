package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.game.GameObject;

import java.util.function.Predicate;

/**
 * Resolves one check of an {@link InventoryLoadStrategy} into an item predicate.
 * Filters whose check is not configured in the strategy must accept every item.
 */
@FunctionalInterface
public interface InventoryLoadFilter {

    Predicate<GameObject> create(InventoryLoadStrategy strategy);

}
