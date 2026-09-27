package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class MenuSettings {

    private TextureDisplay backgroundTexture;
    private String backgroundMode;
    private double backgroundParallax;
    private int backgroundWidth;
    private int backgroundHeight;
    private List<String> decorTextures;
    private int decorCount;
    private int decorFrames;
    private boolean dottedBackground;
    private LinkColors linkColors;
    private double minScale;
    private double maxScale;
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
