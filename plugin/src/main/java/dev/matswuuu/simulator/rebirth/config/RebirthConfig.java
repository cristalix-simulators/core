package dev.matswuuu.simulator.rebirth.config;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;
import java.util.Set;

@Data
public class RebirthConfig {

    @NotEmpty
    private Set<RebirthLevelProperties> levels;
    private Map<Integer, RebirthLevelProperties> cacheLevels;

    public void setLevels(Set<RebirthLevelProperties> levels) {
        this.levels = levels;

        this.cacheLevels = new Int2ObjectOpenHashMap<>();
        for (RebirthLevelProperties level : levels) {
            cacheLevels.put(level.getRebirth(), level);
        }
    }

    public Map<Integer, RebirthLevelProperties> getLevels() {
        return cacheLevels;
    }

}
