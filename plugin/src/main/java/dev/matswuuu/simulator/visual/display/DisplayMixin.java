package dev.matswuuu.simulator.visual.display;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.OptBoolean;
import dev.matswuuu.simulator.game.aura.config.AuraTextureDisplay;
import dev.matswuuu.simulator.visual.display.item.BukkitItemDisplay;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type",
        requireTypeIdForSubtypes = OptBoolean.FALSE
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = TextureDisplay.class, name = TextureDisplay.TYPE),
        @JsonSubTypes.Type(value = ModelDisplay.class, name = ModelDisplay.TYPE),
        @JsonSubTypes.Type(value = TextDisplay.class, name = TextDisplay.TYPE),
        @JsonSubTypes.Type(value = BukkitItemDisplay.class, name = BukkitItemDisplay.TYPE),
        @JsonSubTypes.Type(value = EntityModelDisplay.class, name = EntityModelDisplay.TYPE),
        @JsonSubTypes.Type(value = AuraTextureDisplay.class, name = AuraTextureDisplay.TYPE)
})
public interface DisplayMixin {

}
