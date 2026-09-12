package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.booster.config.BoosterItemDefinition;
import dev.matswuuu.simulator.number.BigNumber;

public class BoosterItemFactory implements GameObjectFactory<BoosterItemDefinition, BoosterItem> {

    @Override
    public Class<?> getDefinitionType() {
        return BoosterItemDefinition.class;
    }

    @Override
    public BoosterItem create(BoosterItemDefinition definition) {
        BoosterItem item = new BoosterItem();
        item.setName(definition.getName());
        item.setQuantity(new BigNumber(0));
        normalize(definition, item);
        return item;
    }

    @Override
    public void normalize(BoosterItemDefinition definition, BoosterItem item) {
        if (definition.supports(item)) {
            item.setDisplayName(definition.getDisplayName());
            item.setDescription(definition.getDescription());
            item.setTextureDisplay(definition.getTextureDisplay());
            item.setBoosterType(definition.getBoosterType());
            item.setBuff(definition.getBuff());
            item.setValue(definition.getValue());
            item.setDurationMillis(definition.getDurationMillis());
            item.setLocalizedName(definition.getLocalizedName());
            item.setEmoji(definition.getEmoji());
        }
    }

}
