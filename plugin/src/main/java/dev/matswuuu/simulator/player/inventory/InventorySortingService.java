package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectSorterDonateProcessor;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Slf4j
public final class InventorySortingService {

    private InventorySortingService() {
    }

    public static boolean hasSorter(SimulatorPlayer simulatorPlayer) {
        return simulatorPlayer != null
                && simulatorPlayer.getPurchasedDonate().containsKey(GameObjectSorterDonateProcessor.DONATE_ID);
    }

    public static <T extends GameObject> List<T> sort(List<T> items,
                                                      InventorySortSettings settings,
                                                      String pageId,
                                                      SimulatorPlayer simulatorPlayer) {
        InventorySortSettings effectiveSettings = settings;
        if (!hasSorter(simulatorPlayer)) {
            if (settings != null) {
                log.info("Ignored custom sort settings without sorter donate. playerId={}, pageId={}",
                        simulatorPlayer == null ? null : simulatorPlayer.getId(), pageId);
            }
            effectiveSettings = null;
        }
        List<T> sorted = new ArrayList<>(items);
        Comparator<T> classComparator = buildClassComparator();
        Comparator<T> modalComparator = buildModalComparator(effectiveSettings);
        Comparator<T> defaultComparator = buildDefaultComparator(pageId);

        Comparator<T> combined = classComparator;
        if (modalComparator != null) {
            combined = combined.thenComparing(modalComparator);
        }
        if (defaultComparator != null) {
            combined = combined.thenComparing(defaultComparator);
        }

        sorted.sort(combined);
        return sorted;
    }

    private static <T extends GameObject> Comparator<T> buildClassComparator() {
        return Comparator.comparing((T item) -> item.getClass().getName());
    }

    public static <T extends GameObject> Comparator<T> buildModalComparator(InventorySortSettings settings) {
        if (settings == null) {
            return null;
        }
        Comparator<T> comparator = null;
        if (settings.getRarityMode() == InventorySortSettings.RarityMode.ASC) {
            comparator = Comparator.comparingInt(InventorySortingService::getRarityOrdinal);
        } else if (settings.getRarityMode() == InventorySortSettings.RarityMode.DESC) {
            comparator = Comparator.<T>comparingInt(InventorySortingService::getRarityOrdinal).reversed();
        }
        List<String> orderedStats = settings.getOrderedStatNames();
        if (orderedStats != null) {
            for (String statName : orderedStats) {
                if (statName == null) {
                    continue;
                }
                Comparator<Double> valueOrder = settings.getStatDirection() == InventorySortSettings.StatDirection.ASC
                        ? Comparator.naturalOrder()
                        : Comparator.reverseOrder();
                Comparator<T> statComparator = Comparator.comparing(
                        item -> getStatValue(item, statName),
                        Comparator.nullsLast(valueOrder)
                );
                comparator = comparator == null ? statComparator : comparator.thenComparing(statComparator);
            }
        }
        return comparator;
    }

    @SuppressWarnings("unchecked")
    private static <T extends GameObject> Comparator<T> buildDefaultComparator(String pageId) {
        if ("aura".equals(pageId)) {
            return (Comparator<T>) Comparator.comparing(Aura::isSelected)
                    .reversed()
                    .thenComparing(
                            Comparator.comparing(
                                    Aura::getRarity,
                                    Comparator.nullsLast(Comparator.naturalOrder())
                            ).reversed()
                    );
        }
        if ("pet".equals(pageId)) {
            return (Comparator<T>) Comparator.comparing(Pet::isSelected)
                    .reversed()
                    .thenComparing(
                            Comparator.comparing(
                                    Pet::getRarity,
                                    Comparator.nullsLast(Comparator.naturalOrder())
                            ).reversed()
                    );
        }
        if ("other".equals(pageId)) {
            return Comparator.comparingInt(InventorySortingService::getRarityOrdinal);
        }
        return null;
    }

    private static int getRarityOrdinal(GameObject item) {
        if (!(item instanceof HasRarity)) {
            return 0;
        }
        Rarity rarity = ((HasRarity) item).getRarity();
        return rarity == null ? 0 : rarity.ordinal();
    }

    private static Double getStatValue(GameObject item, String statName) {
        if (!(item instanceof HasStats) || statName == null) {
            return null;
        }
        Collection<Stat> stats = ((HasStats) item).getStats();
        if (stats == null) {
            return null;
        }
        for (Stat stat : stats) {
            if (stat != null && stat.getName() != null && stat.getName().equalsIgnoreCase(statName)) {
                return stat.getValue();
            }
        }
        return null;
    }
}
