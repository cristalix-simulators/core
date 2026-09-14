package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.awakening.config.AwakeningProtectionCatalystDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class AwakeningProtectionCatalystFactory implements GameObjectFactory<AwakeningProtectionCatalystDefinition, AwakeningProtectionCatalyst> {

    @Override
    public Class<?> getDefinitionType() {
        return AwakeningProtectionCatalystDefinition.class;
    }

    @Override
    public AwakeningProtectionCatalyst create(AwakeningProtectionCatalystDefinition definition) {
        AwakeningProtectionCatalyst item = new AwakeningProtectionCatalyst();
        item.setName(definition.getName());
        item.setQuantity(new BigNumber(0));
        normalize(definition, item);
        return item;
    }

    @Override
    public void normalize(AwakeningProtectionCatalystDefinition definition, AwakeningProtectionCatalyst item) {
        if (definition.supports(item)) {
            item.setDisplayName(definition.getDisplayName());
            item.setDescription(definition.getDescription());
            item.setTextureDisplay(definition.getTextureDisplay());
            item.setItemDisplay(definition.getItemDisplay());
        }
    }

}
