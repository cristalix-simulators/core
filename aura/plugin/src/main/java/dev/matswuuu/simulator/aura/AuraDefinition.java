package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AuraDefinition implements GameObjectDefinition<Aura>, HasRarityDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private Rarity rarity;
    @NotNull
    private StatRangeSet stats;

    @Override
    public boolean supports(GameObject object) {
        if (object.getClass() != Aura.class) {
            return false;
        }

        Aura aura = (Aura) object;
        return GameObjectDefinition.super.supports(aura)
                && HasRarityDefinition.super.supports(aura);
    }

}
