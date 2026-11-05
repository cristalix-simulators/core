package dev.matswuuu.simulator.random;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.concurrent.ThreadLocalRandom;

@Data
public class IntRange {

    @SerializedName("min")
    private int min;
    @SerializedName("max")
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
        return min == max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    public int normalize(int value) {
        return Math.max(min, Math.min(max, value));
    }

}
