package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;

public class GameResourceFactory implements GameObjectFactory<GameResourceDefinition, GameResource> {

    @Override
    public Class<?> getDefinitionType() {
        return GameResourceDefinition.class;
    }

    @Override
    public GameResource create(GameResourceDefinition properties) {
        GameResource resource = new GameResource();
        resource.setName(properties.getName());
        resource.setValue(properties.getValue());
        normalize(properties, resource);
        return resource;
    }

    @Override
    public void normalize(GameResourceDefinition properties, GameResource resource) {
        if (properties.supports(resource)) {
            resource.setDisplayName(properties.getDisplayName());
            resource.setDescription(properties.getDescription());
            resource.setTextureDisplay(properties.getTextureDisplay());
        }
    }

}
