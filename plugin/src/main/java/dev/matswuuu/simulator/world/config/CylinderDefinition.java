package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.math.V3;

/**
 * A cylinder: a column standing on a base center.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public final class CylinderDefinition extends WorldObjectDefinition {

    public static final String TYPE = "cylinder";

    /**
     * The middle of the base. The column reaches from the height of this point up to
     * {@link #height} above it.
     */
    @NotNull
    private V3 base;
    @PositiveOrZero
    private double radius;
    @PositiveOrZero
    private double height;

}
