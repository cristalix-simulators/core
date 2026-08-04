package dev.matswuuu.simulator.upgradetree.config;

import dev.matswuuu.simulator.visual.display.Display;
import gg.cristalix.wada.color.Color;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class UpgradeTreeConfig {

    private boolean coloredNodes = true;
    private String description;
    private boolean resetButtonEnabled;
    private boolean resetButtonActive;
//    @NotEmpty
//    private Set<UpgradeTreeNodeConfig> nodes;

    public Set<UpgradeTreeNodeConfig> getNodes() {
        return Collections.emptyNavigableSet();
    }

    @Data
    public static class UpgradeTreeNodeConfig {

        @NotBlank
        private String id;
        @Size(min = 2, max = 2)
        private double[] size;
        @Size(min = 2, max = 2)
        private double[] pos;
        @NotNull
        private Color color;
        @NotBlank
        private String description;
        private boolean anyParentUpgrade;
        @NotNull
        private Display display;
        private Set<String> parents = Collections.emptySet();
        private Map<String, Integer> cost = Collections.emptyMap();
        private Map<String, Integer> reward = Collections.emptyMap();

    }

}