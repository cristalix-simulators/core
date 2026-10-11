package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class NodeSettings {

    @NotEmpty
    @NotNull
    private double[] pos;
    @NotNull
    private double[] rotation = {};
    @NotNull
    @Size(min = 2, max = 2)
    private double[] size;
    @NotNull
    private Display texture;
    private String locked;
    private String excluded;
    private String available;
    private String affordable;
    private String unlocked;

}
