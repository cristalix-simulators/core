package dev.matswuuu.simulator.world.config;

import lombok.Data;

@Data
public class MapProperties {

    public static final int LATEST_VERSION = -1;

    private String group;
    private String name;
    private int version = LATEST_VERSION;

}
