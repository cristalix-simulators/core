package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class LocationHintData extends WorldHintData {

    public static final String TYPE = "location";

    /**
     * World coordinates: x, y, z.
     */
    private double[] pos;

}
