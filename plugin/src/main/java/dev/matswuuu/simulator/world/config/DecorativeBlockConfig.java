package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class DecorativeBlockConfig {

    /**
     * Legacy block type ids that are replaced with air per player while
     * {@code hideDecorativeBlocks} is enabled. Hiding is visual only:
     * collision, mining and all other server state stay untouched.
     */
    @NotNull
    private Set<Integer> blockIds = Collections.emptySet();
    /**
     * Chunk radius around the player that is re-pushed when the setting toggles.
     * Fresh chunk loads always use the live setting, so this only covers chunks
     * the client already holds.
     */
    @Min(1)
    private int refreshRadiusChunks = 8;

}
