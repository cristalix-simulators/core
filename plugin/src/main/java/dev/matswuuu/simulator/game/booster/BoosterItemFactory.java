package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.booster.config.StatBoosterItemDefinition;
import dev.matswuuu.simulator.number.BigNumber;

public class BoosterItemFactory implements GameObjectFactory<StatBoosterItemDefinition, StatBoosterItem> {

    @Override
    public Class<?> getDefinitionType() {
        return StatBoosterItemDefinition.class;
    }

    @Override
    public StatBoosterItem create(StatBoosterItemDefinition definition) {
        StatBoosterItem item = new StatBoosterItem();
        item.setName(definition.getName());
        item.setQuantity(new BigNumber(0));
        normalize(definition, item);
        return item;
    }

    @Override
    public void normalize(StatBoosterItemDefinition definition, StatBoosterItem item) {
        if (definition.supports(item)) {
            item.setDisplayName(definition.getDisplayName());
            item.setDescription(definition.getDescription());
            item.setTextureDisplay(definition.getTextureDisplay());
            item.setItemDisplay(definition.getItemDisplay());
            item.setBoosterType(definition.getBoosterType());
            item.setStat(definition.getStat().copy());
            item.setDuration(definition.getDuration());
            item.setEmoji(definition.getEmoji());
        }
    }

}
