package dev.matswuuu.simulator.aura;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class AuraTextureDisplay extends TextureDisplay {

    public static final String TYPE = "aura-texture";

    @SerializedName("name")
    private String name;

    @Override
    public AuraTextureDisplay copy() {
        AuraTextureDisplay display = new AuraTextureDisplay();
        copyTo(display);
        display.setName(getName());
        return display;
    }

}
