package dev.matswuuu.simulator.player;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.pet.Pet;
import lombok.Data;

import java.util.*;

@Data
public abstract class SimulatorPlayerInventory {

    public static final String OTHER = "other";

    private Map<String, Integer> limits = new HashMap<>();
    private Set<String> unlimitedItems = new HashSet<>();
    private Set<String> unlimitedItemTypes = new HashSet<>();
    private int defaultItemLimit;
    private Multimap<String, GameObject> items = ArrayListMultimap.create();

    public String getType(GameObject item) {
        return GameObject.REGISTRY.getSubtype(item.getClass());
    }

    public String getSection(String itemType) {
        return switch (itemType) {
            case Aura.TYPE -> Aura.TYPE;
            case Pet.TYPE -> Pet.TYPE;
            default -> OTHER;
        };
    }

    public String getSection(GameObject item) {
        return getSection(getType(item));
    }

    public int getLimit(String itemType) {
        return limits.getOrDefault(itemType, defaultItemLimit);
    }

    public int getLimit(GameObject item) {
        return getLimit(getType(item));
    }

    public boolean isUnlimitedType(String itemType) {
        return unlimitedItemTypes.contains(itemType);
    }

    public boolean isUnlimited(GameObject item) {
        return unlimitedItems.contains(item.getName()) || isUnlimitedType(getType(item));
    }

    public boolean isLimitReached(String section, GameObject item) {
        String itemType = getType(item);
        return !isUnlimited(item)
                && countItem(section, itemType) >= getLimit(itemType);
    }

    public long countItem(String section, String itemType) {
        return getItems(section).stream()
                .filter(item -> getType(item).equals(itemType))
                .mapToLong(item -> {
                    if (isUnlimited(item)) {
                        return 0;
                    }
                    if (item instanceof CountableItem countableItem) {
                        return countableItem.getQuantity().toLong();
                    }

                    return 1;
                })
                .sum();
    }

    public long countItem(String section, GameObject item) {
        return countItem(section, getType(item));
    }

    public long countItem(GameObject item) {
        return countItem(getSection(item), item);
    }

    public long countItem(String itemType) {
        return countItem(getSection(itemType), itemType);
    }

    AddResult addItem(String section, GameObject item) {
        if (isLimitReached(section, item)) {
            return AddResult.LIMIT_REACHED;
        } else {
            if (item instanceof CountableItem countableItem) {
                items.get(section).stream()
                        .filter(existing -> existing.getStackKey().equals(item.getStackKey()))
                        .findFirst()
                        .map(existing -> (CountableItem) existing)
                        .ifPresentOrElse(
                                existing -> existing.setQuantity(existing.getQuantity().add(countableItem.getQuantity())),
                                () -> items.put(section, item)
                        );

            } else {
                items.put(section, item);
            }
            return AddResult.SUCCESS;
        }
    }

    AddResult addItem(GameObject item) {
        return addItem(getSection(item), item);
    }

    void removeItem(String section, GameObject item) {
        items.remove(section, item);
    }

    void removeItem(GameObject item) {
        removeItem(getSection(item), item);
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject> List<T> getItems(String section) {
        return (List<T>) items.get(section);
    }

    @SuppressWarnings("unchecked")
    private <T extends GameObject> Optional<T> getItem(Collection<GameObject> items,
                                                       String name) {
        return items.stream()
                .filter(item -> item.getName().equals(name))
                .findFirst()
                .map(item -> (T) item);
    }

    public <T extends GameObject> Optional<T> getItem(String section, String name) {
        return getItem(getItems(section), name);
    }

    public <T extends GameObject> Optional<T> getItem(String name) {
        return getItem(items.values(), name);
    }

    @SuppressWarnings("unchecked")
    private <T extends GameObject> Optional<T> getItem(Collection<GameObject> items,
                                                       UUID itemId) {
        return items.stream()
                .filter(item -> item instanceof IdentifiableGameObject identifiable &&
                        identifiable.getId().equals(itemId))
                .findFirst()
                .map(item -> (T) item);
    }

    public <T extends GameObject> Optional<T> getItem(String section, UUID itemId) {
        return getItem(getItems(section), itemId);
    }

    public <T extends GameObject> Optional<T> getItem(UUID itemId) {
        return getItem(items.values(), itemId);
    }

    private <T extends GameObject> List<T> getItems(Collection<GameObject> items,
                                                    Class<T> itemClass) {
        return items.stream()
                .filter(itemClass::isInstance)
                .map(itemClass::cast)
                .toList();
    }

    public <T extends GameObject> List<T> getItems(String section, Class<T> itemClass) {
        return getItems(getItems(section), itemClass);
    }

    public <T extends GameObject> List<T> getItems(Class<T> itemClass) {
        return getItems(items.values(), itemClass);
    }

    public enum AddResult {
        SUCCESS,
        LIMIT_REACHED
    }

}
