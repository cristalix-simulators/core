package dev.matswuuu.simulator.world;

import lombok.*;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NpcWorldEntity extends WorldEntity {

    public static final String TYPE = "npc";

    private String description;
    private double[] location;

}
