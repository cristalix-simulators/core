package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class WorldEntityDisplaySettings {

    private double[] buttonSize = {60, 60};
    private double[] size = {32, 32};
    private double[] pos = {0, 0, 0};
    private double[] rotation = {0, 0, 0};
    private double scale = 1;

    private Display display;
}
