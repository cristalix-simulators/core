package dev.matswuuu.simulator.aura;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AuraDefinition implements GameObjectDefinition<Aura>, HasRarityDefinition, HasStatsDefinition {

    @NotBlank
    @SerializedName("name")
    private String name;
    @NotBlank
    @SerializedName("displayName")
    private String displayName;
    @NotBlank
    @SerializedName("description")
    private String description;
    @NotNull
    @SerializedName("textureDisplay")
    private AuraTextureDisplay textureDisplay;
    @NotNull
    @SerializedName("rarity")
    private Rarity rarity;
    @NotNull
    @SerializedName("stats")
    private StatRangeSet stats;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarityDefinition.super.getExtraDescription());
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Display getDisplay() {
        return textureDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public boolean supports(GameObject object) {
        if (object.getClass() != Aura.class) {
            return false;
        }

        Aura aura = (Aura) object;
        return GameObjectDefinition.super.supports(aura);
    }

}
