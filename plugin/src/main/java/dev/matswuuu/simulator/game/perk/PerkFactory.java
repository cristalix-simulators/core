package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.perk.config.PerkDefinition;

public class PerkFactory implements GameObjectFactory<PerkDefinition, Perk> {

    @Override
    public Class<?> getDefinitionType() {
        return PerkDefinition.class;
    }

    @Override
    public Perk create(PerkDefinition definition) {
        Perk perk = new Perk();
        perk.setName(definition.getName());
        normalize(definition, perk);
        return perk;
    }

    @Override
    public void normalize(PerkDefinition definition, Perk perk) {
        perk.setDisplayName(definition.getDisplayName());
        perk.setDescription(definition.getDescription());
        perk.setTextureDisplay(definition.getTextureDisplay());
    }

}
