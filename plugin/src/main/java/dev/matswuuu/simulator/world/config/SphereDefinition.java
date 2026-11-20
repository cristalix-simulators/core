package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.math.V3;

/**
 * A sphere: a ball around a center.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public final class SphereDefinition extends WorldObjectDefinition {

    public static final String TYPE = "sphere";

    @NotNull
    private V3 center;
    @PositiveOrZero
    private double radius;

}
