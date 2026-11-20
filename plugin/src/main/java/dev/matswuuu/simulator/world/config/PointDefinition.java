package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.math.V3;

/**
 * A point: a single spot in the world.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public final class PointDefinition extends WorldObjectDefinition {

    public static final String TYPE = "point";

    @NotNull
    private V3 position;

}
