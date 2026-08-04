package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@Data
public class UpgradeTreeNode {

    private String id;
    private double[] size;
    private double[] pos;
    private int color;
    private String description;
    private boolean anyParentUpgrade;
    private boolean upgraded;
    private Display display;
    private List<String> parents;

}