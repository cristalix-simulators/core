package dev.matswuuu.simulator.game.perk.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.game.perk.VipPerk;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.world.NpcWorldEntity;
import dev.matswuuu.simulator.world.config.worldentity.NpcMetadataDefinition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type",
        defaultImpl = PerkDefinition.class
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = VipPerkDefinition.class, name = VipPerk.TYPE)
})
@Data
public class PerkDefinition implements GameObjectDefinition<Perk> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextureDisplay textureDisplay;

}
