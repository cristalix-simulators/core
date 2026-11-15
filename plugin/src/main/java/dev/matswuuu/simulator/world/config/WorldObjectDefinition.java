package dev.matswuuu.simulator.world.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * The description of a world object the config adds to a world.
 * <p>
 * The object itself cannot be part of the config: a world object of the map library is bound to a
 * world, and the world does not exist while the config is read. So the config describes the
 * object, and it is created against the world that was loaded, once the world is loaded.
 * <p>
 * The {@code type} property of the config value picks the implementation.
 */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = PointDefinition.class, name = PointDefinition.TYPE),
        @JsonSubTypes.Type(value = CubeDefinition.class, name = CubeDefinition.TYPE),
        @JsonSubTypes.Type(value = SphereDefinition.class, name = SphereDefinition.TYPE),
        @JsonSubTypes.Type(value = CylinderDefinition.class, name = CylinderDefinition.TYPE),
        @JsonSubTypes.Type(value = PolygonDefinition.class, name = PolygonDefinition.TYPE)
})
@Data
public abstract class WorldObjectDefinition {

    /**
     * The name the object is looked up by. It shares the namespace with the points and the zones
     * of the map.
     */
    @NotBlank
    private String name;
    /**
     * The tag of the object, the same one a point or a zone of the map carries.
     */
    private String tag;

}
