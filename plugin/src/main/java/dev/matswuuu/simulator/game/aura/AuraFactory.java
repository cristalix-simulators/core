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
    public Aura create(AuraDefinition properties) {
        Aura aura = new Aura();
        aura.setName(properties.getName());
        aura.setRarity(properties.getRarity());
        aura.setStats(properties.getStats().random());
        normalize(properties, aura);
        return aura;
    }

    @Override
    public void normalize(AuraDefinition definition, Aura aura) {
        if (definition.supports(aura)) {
            aura.setDisplayName(definition.getDisplayName());
            aura.setDescription(definition.getDescription());
            definition.getStats().normalize(aura.getStats());
        }
    }

}
