package dev.matswuuu.simulator.menu;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GraphNodeSettings {

    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation;
    @SerializedName("size")
    private double[] size;
    @SerializedName("texture")
    private Display texture;
    @SerializedName("locked")
    private String locked;
    @SerializedName("excluded")
    private String excluded;
    @SerializedName("available")
    private String available;
    @SerializedName("affordable")
    private String affordable;
    @SerializedName("unlocked")
    private String unlocked;

}
