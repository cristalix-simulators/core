package dev.matswuuu.simulator.game.aura.config;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class AuraTextureDisplay extends TextureDisplay {

    public static final String TYPE = "aura-texture";

    private String name;

    @Override
    public AuraTextureDisplay copy() {
        AuraTextureDisplay display = new AuraTextureDisplay();
        copyTo(display);
        display.setName(getName());
        return display;
    }

}
