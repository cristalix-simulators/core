package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.perk.config.PerkDefinition;
import dev.matswuuu.simulator.game.perk.config.VipPerkDefinition;

public class VipPerkFactory implements GameObjectFactory<VipPerkDefinition, Perk> {

    @Override
    public Class<?> getDefinitionType() {
        return VipPerkDefinition.class;
    }

    @Override
    public Perk create(VipPerkDefinition definition) {
        VipPerk perk = new VipPerk();
        perk.setName(definition.getName());
        normalize(definition, perk);
        return perk;
    }

    @Override
    public void normalize(VipPerkDefinition definition, Perk perk) {
        perk.setDisplayName(definition.getDisplayName());
        perk.setDescription(definition.getDescription());
        perk.setTextureDisplay(definition.getTextureDisplay());
    }

}
