package dev.matswuuu.simulator.util;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToDoubleFunction;

public class WeightedRandomPicker<T> {

    private final Map<T, Double> probabilities;
    private final Random random = ThreadLocalRandom.current();
    private final double totalProbability;

    public WeightedRandomPicker(Map<T, Double> probabilities) {
        this.probabilities = Objects.requireNonNull(probabilities, "probabilities");
        this.totalProbability = getTotalProbability(probabilities);
    }

    public WeightedRandomPicker(Iterable<T> objects, ToDoubleFunction<T> probabilityExtractor) {
        this.probabilities = new HashMap<>();
        for (T object : objects) {
            double probability = probabilityExtractor.applyAsDouble(object);
            probabilities.put(object, probability);
        }
        this.totalProbability = getTotalProbability(probabilities);
    }

    public T pick() {
        double randomProbability = random.nextDouble() * totalProbability;
        double currentProbability = 0D;
        T lastValue = null;

        for (Map.Entry<T, Double> entry : probabilities.entrySet()) {
            T value = Objects.requireNonNull(entry.getKey(), "probability value");
            double probability = entry.getValue();
            if (probability == 0D) {
                continue;
            }

            currentProbability += probability;
            lastValue = value;

            if (randomProbability < currentProbability) {
                return value;
            }
        }

        return lastValue;
    }

    public List<? extends T> pick(int count) {
        List<T> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            result.add(pick());
        }
        return result;
    }

    private double getTotalProbability(Map<T, Double> probabilities) {
        if (probabilities.isEmpty()) {
            throw new IllegalArgumentException("Probabilities map must not be empty");
        }

        double totalProbability = 0D;
        for (Double probability : probabilities.values()) {
            if (probability == null) {
                throw new IllegalArgumentException("Probability must not be null");
            }
            if (Double.isNaN(probability) || Double.isInfinite(probability) || probability < 0D) {
                throw new IllegalArgumentException("Probability must be finite and non-negative");
            }

            totalProbability += probability;
        }

        if (totalProbability <= 0D) {
            throw new IllegalArgumentException("Total probability must be positive");
        }

        return totalProbability;
    }

}
