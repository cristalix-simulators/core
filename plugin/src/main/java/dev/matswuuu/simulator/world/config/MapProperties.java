package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MapProperties {

    public static final int LATEST_VERSION = -1;

    @NotBlank
    private String group;
    @NotBlank
    private String name;
    private int version = LATEST_VERSION;

}
