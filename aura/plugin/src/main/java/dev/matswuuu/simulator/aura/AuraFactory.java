package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.aura.config.AuraDefinition;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectFactory;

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
    public void normalize(AuraDefinition properties, Aura aura) {
        if (properties.supports(aura)) {
            aura.setDisplayName(properties.getDisplayName());
            aura.setDescription(properties.getDescription());
            properties.getStats().normalize(aura.getStats());
        }
    }

}
