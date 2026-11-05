package dev.matswuuu.simulator.world;

import com.google.gson.annotations.SerializedName;
import lombok.*;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NpcWorldEntity extends WorldEntity {

    public static final String TYPE = "npc";

    @SerializedName("description")
    private String description;
    @SerializedName("location")
    private double[] location;

}
