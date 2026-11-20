package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.math.V3;

import java.util.List;

/**
 * A polygon: a column with a custom outline.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public final class PolygonDefinition extends WorldObjectDefinition {

    public static final String TYPE = "polygon";

    /**
     * The outline. Three vertices are the least a polygon can have.
     */
    @NotNull
    @Size(min = 3)
    private List<@NotNull V3> vertices;
    private double minY;
    private double maxY;

}
