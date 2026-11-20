package dev.matswuuu.simulator.game;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.OptBoolean;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        requireTypeIdForSubtypes = OptBoolean.FALSE,
        property = "type"
)
public interface GameObjectDefinitionMixin {

}
