package dev.matswuuu.simulator.world.config;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecorativeBlockConfigTest {

    @Test
    void defaultsHideNothing() {
        DecorativeBlockConfig config = new DecorativeBlockConfig();
        assertTrue(config.getBlockIds().isEmpty());
        assertTrue(config.getRefreshRadiusChunks() > 0);
    }

    @Test
    void blockIdsAreConfigurable() {
        DecorativeBlockConfig config = new DecorativeBlockConfig();
        config.setBlockIds(Set.of(31, 37, 38));
        assertEquals(Set.of(31, 37, 38), config.getBlockIds());
    }
}
