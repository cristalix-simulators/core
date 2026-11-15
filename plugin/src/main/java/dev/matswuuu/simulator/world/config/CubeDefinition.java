package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.math.V3;

/**
 * A cube: the box between two corners.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public final class CubeDefinition extends WorldObjectDefinition {

    public static final String TYPE = "cube";

    @NotNull
    private V3 min;
    @NotNull
    private V3 max;

}
