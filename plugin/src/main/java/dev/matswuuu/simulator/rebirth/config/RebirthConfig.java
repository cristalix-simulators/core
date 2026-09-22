package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.reward.config.StatReward;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

@Data
public class RebirthConfig {

    @NotEmpty
    private Set<@Valid RebirthLevelProperties> levels;
    @NotEmpty
    private Map<@NotBlank String, @Valid RebirthTalentNode> talentNodes;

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

    public static class EnrichingProvider implements EnrichingStatsProvider {

        private final ConfigSupplier<RebirthConfig> rebirthConfig;

        public EnrichingProvider(ConfigSupplier<RebirthConfig> rebirthConfig) {
            this.rebirthConfig = rebirthConfig;
        }

        @Override
        public Collection<Stat> getStats() {
            return rebirthConfig.get().getLevels().values().stream()
                    .flatMap(levelProperties -> levelProperties.getRewards().stream())
                    .filter(reward -> reward instanceof StatReward)
                    .map(reward -> ((StatReward) reward).getStat())
                    .toList();
        }

    }

}
