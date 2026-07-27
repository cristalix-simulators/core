package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;
import dev.matswuuu.simulator.game.aura.config.AuraTextureDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.wada.component.aura.data.AuraTexture;

import java.util.Optional;
import java.util.UUID;

public class AuraFactory implements GameObjectFactory<AuraDefinition, Aura> {

    @Override
    public Class<?> getDefinitionType() {
        return AuraDefinition.class;
    }

    @Override
    public Aura create(AuraDefinition definition) {
        Aura aura = new Aura();
        aura.setId(UUID.randomUUID());
        aura.setName(definition.getName());
        aura.setStats(definition.getStats().random());
        normalize(definition, aura);
        return aura;
    }

    @Override
    public void normalize(AuraDefinition definition, Aura aura) {
        if (definition.supports(aura)) {
            aura.setDisplayName(definition.getDisplayName());
            aura.setDescription(definition.getDescription());
            aura.setRarity(definition.getRarity());
            definition.getStats().normalize(aura.getStats());

            AuraTextureDisplay display = definition.getTextureDisplay();
            AuraTexture auraTexture = Optional.ofNullable(AuraTexture.getByName(display.getName()))
                    .orElseGet(() -> new AuraTexture(display.getPath(), display.getHash()));
            if (auraTexture.getUrl() == null || auraTexture.getHash() == null) {
                throw new IllegalStateException("Invalid aura texture for: %s".formatted(aura.getName()));
            }

            TextureDisplay finalDisplay = new TextureDisplay();
            finalDisplay.setPath(auraTexture.getUrl());
            finalDisplay.setHash(auraTexture.getHash());
            aura.setTextureDisplay(finalDisplay);
        }
    }

}
