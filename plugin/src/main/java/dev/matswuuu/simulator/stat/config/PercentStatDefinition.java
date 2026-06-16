package dev.matswuuu.simulator.stat.config;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStatDefinition extends StatDefinition {

    private double minValue = Double.MIN_VALUE;
    private double maxValue = Double.MAX_VALUE;

}
