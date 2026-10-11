package dev.matswuuu.simulator.menu;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GraphNodeSettings {

    private double[] pos;
    private double[] rotation;
    private double[] size;
    private Display texture;
    private String locked;
    private String excluded;
    private String available;
    private String affordable;
    private String unlocked;

}
