package dev.matswuuu.simulator.game.aura.config;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.Display;
import gg.cristalix.wada.component.aura.data.AuraTexture;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Data
public class AuraDefinition implements GameObjectDefinition<Aura>, HasRarityDefinition, HasStatsDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private AuraTextureDisplay textureDisplay;
    @NotNull
    private Rarity rarity;
    @NotNull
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

    public void setTextureDisplay(AuraTextureDisplay textureDisplay) {
        AuraTexture auraTexture = Optional.ofNullable(AuraTexture.getByName(textureDisplay.getName()))
                .orElseGet(() -> new AuraTexture(textureDisplay.getPath(), textureDisplay.getHash()));
        if (auraTexture.getUrl() == null || auraTexture.getHash() == null) {
            throw new IllegalStateException("Invalid aura texture for: %s".formatted(name));
        }

        this.textureDisplay = textureDisplay.copy();
        this.textureDisplay.setPath(auraTexture.getUrl());
        this.textureDisplay.setHash(auraTexture.getHash());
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
