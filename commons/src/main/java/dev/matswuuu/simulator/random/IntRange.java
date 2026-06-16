package dev.matswuuu.simulator.random;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.concurrent.ThreadLocalRandom;

@Data
public class IntRange {

    private int min;
    private int max;

    public IntRange(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public IntRange() {
        this.min = 0;
        this.max = 0;
    }

    public int random() {
        return min == max ? min : ThreadLocalRandom.current().nextInt(min, max);
    }

    public int normalize(int value) {
        return Math.max(min, Math.min(max, value));
    }

}
