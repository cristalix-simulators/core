package dev.matswuuu.simulator.world;

import dev.matswuuu.world.BaseWorld;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@Getter
public abstract class GameWorld {

    public static final long NO_CONSTANT_TIME = -1;

    private final BaseWorld map;
    @Builder.Default
    private final long constantTime = NO_CONSTANT_TIME;

}
