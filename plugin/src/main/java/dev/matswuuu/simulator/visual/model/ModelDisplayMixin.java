package dev.matswuuu.simulator.visual.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type",
        include = JsonTypeInfo.As.PROPERTY,
        defaultImpl = EntityModelDisplay.class
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = EntityModelDisplay.class, name = EntityModelDisplay.TYPE)
})
public abstract class ModelDisplayMixin {

}
