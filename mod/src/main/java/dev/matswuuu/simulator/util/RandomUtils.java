package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.lootbox.LootBoxReward;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class RandomUtils {

    private static final ThreadLocalRandom RANDOM = ThreadLocalRandom.current();

    public static double nextDouble(double min, double max) {
        return RANDOM.nextDouble(min, max);
    }

    public static <T> T getRandom(Collection<T> collection) {
        int index = RANDOM.nextInt(collection.size());
        return collection instanceof List ?
                ((List<T>) collection).get(index) : new ArrayList<>(collection).get(index);
    }

}
