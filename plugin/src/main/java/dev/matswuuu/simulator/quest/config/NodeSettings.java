package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NodeSettings {

    @NotEmpty
    @NotNull
    private double[] pos;
    @NotNull
    private double[] rotation = {};
    @NotNull
    private Display texture;
    private String locked;
    private String excluded;
    private String available;
    private String affordable;
    private String unlocked;

}
