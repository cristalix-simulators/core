package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.config.wada.sound.SoundProperties;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;
import java.util.Set;

@Data
public class RebirthConfig {

    @NotEmpty
    private Set<@Valid RebirthLevelProperties> levels;
    @NotEmpty
    private Map<@NotBlank String, @Valid RebirthTalentNode> talentNodes;
    private SoundProperties onRebornSound;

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
