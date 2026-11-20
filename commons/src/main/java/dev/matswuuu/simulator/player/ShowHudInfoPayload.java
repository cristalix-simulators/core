package dev.matswuuu.simulator.player;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class ShowHudInfoPayload {

    @SerializedName("id")
    private String id;
    @SerializedName("display")
    private Display display;
    @SerializedName("text")
    private String text;
    @SerializedName("lifetime")
    private Duration lifetime;

}
