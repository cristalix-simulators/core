package dev.matswuuu.simulator.game.resource;

import com.google.common.base.Objects;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import org.apache.commons.lang3.ObjectUtils;

public class GameResourceFactory implements GameObjectFactory<GameResourceDefinition, GameResource> {

    @Override
    public Class<?> getDefinitionType() {
        return GameResourceDefinition.class;
    }

    @Override
    public GameResource create(GameResourceDefinition definition) {
        GameResource resource = new GameResource();
        resource.setName(definition.getName());
        resource.setValue(definition.getValue() == null ? new BigNumber() : definition.getValue().copy());
        normalize(definition, resource);
        return resource;
    }

    @Override
    public void normalize(GameResourceDefinition definition, GameResource resource) {
        if (definition.supports(resource)) {
            resource.setDisplayName(definition.getDisplayName());
            resource.setDescription(definition.getDescription());
            resource.setTextureDisplay(definition.getTextureDisplay());
            resource.setTextDisplay(definition.getTextDisplay());
            resource.setShortFormat(definition.isShortFormat());
        }
    }

}
