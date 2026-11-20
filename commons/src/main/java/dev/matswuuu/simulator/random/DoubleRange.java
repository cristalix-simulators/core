package dev.matswuuu.simulator.random;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.concurrent.ThreadLocalRandom;

@Data
public class DoubleRange {

    @SerializedName("min")
    private double min;
    @SerializedName("max")
    private double max;

    public DoubleRange(double min, double max) {
        this.min = min;
        this.max = max;
    }

    public DoubleRange() {
        this.min = 0;
        this.max = 0;
    }

    public double random() {
        return min == max ? min : ThreadLocalRandom.current().nextDouble(min, max);
    }

    public double normalize(double value) {
        return Math.max(min, Math.min(max, value));
    }

}
