package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@UtilityClass
public class RandomUtils {

    public <T> T choice(Collection<T> collection) {
        List<T> list = collection instanceof List
                ? (List<T>) collection : new ArrayList<>(collection);
        return list.get(ThreadLocalRandom.current().nextInt(list.size()));
    }

}
