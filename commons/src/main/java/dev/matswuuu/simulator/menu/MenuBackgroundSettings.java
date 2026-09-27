package dev.matswuuu.simulator.menu;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class MenuBackgroundSettings {

    private String backgroundTexture;
    private String backgroundMode;
    private double backgroundParallax;
    private int backgroundWidth;
    private int backgroundHeight;
    private boolean dottedBackground;

    private double minScale;
    private double maxScale;

    private List<Display> decorDisplays;
    private int decorCount;
    private int decorFrames;

    private LinkColors linkColors;

    private QuestList list;

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class QuestList {

        private Integer selectedColor;
        private double selectedScale;

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class LinkColors {

        private Integer lockedFill;
        private Integer lockedStroke;
        private Integer availableFill;
        private Integer availableStroke;
        private Integer unlockedFill;
        private Integer unlockedStroke;
        private Integer excludedFill;
        private Integer excludedStroke;

    }

}
