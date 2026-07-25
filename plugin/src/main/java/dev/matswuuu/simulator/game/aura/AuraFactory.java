package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;

public class AuraFactory implements GameObjectFactory<AuraDefinition, Aura> {

    @Override
    public Class<?> getDefinitionType() {
        return AuraDefinition.class;
    }

    @Override
    public Aura create(AuraDefinition definition) {
        Aura aura = new Aura();
        aura.setName(definition.getName());
        aura.setRarity(definition.getRarity());
        aura.setStats(definition.getStats().random());
        normalize(definition, aura);
        return aura;
    }

    @Override
    public void normalize(AuraDefinition definition, Aura aura) {
        if (definition.supports(aura)) {
            aura.setDisplayName(definition.getDisplayName());
            aura.setDescription(definition.getDescription());
            aura.setTextureDisplay(definition.getTextureDisplay());
            definition.getStats().normalize(aura.getStats());
        }
    }

}
