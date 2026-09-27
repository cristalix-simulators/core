package dev.matswuuu.simulator.quest.config;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.wada.color.Color;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class QuestMenuSettings {

    @Valid
    private TextureDisplay backgroundTexture;
    @NotNull
    private BackgroundMode backgroundMode = BackgroundMode.FILL;
    private double backgroundParallax = 0.25;
    private int backgroundWidth = 1920;
    private int backgroundHeight = 1080;

    private List<String> decorTextures = new ArrayList<>();
    private int decorCount = 18;
    private int decorFrames = 1;

    private boolean dottedBackground = true;

    @Valid
    private LinkColors linkColors;

    private double minScale = 0.1;
    private double maxScale = 1.4;

    @Valid
    @NotNull
    private QuestList list = new QuestList();

    /**
     * null selectedColor means the client falls back to its own default.
     */
    @Data
    public static class QuestList {

        private Color selectedColor;
        private double selectedScale = 1.1;

    }

    public enum BackgroundMode {
        NONE,
        TILE,
        FILL,
        FILL_WIDTH,
        FILL_HEIGHT
    }

    @Data
    public static class LinkColors {

        private Color lockedFill;
        private Color lockedStroke;
        private Color availableFill;
        private Color availableStroke;
        private Color unlockedFill;
        private Color unlockedStroke;
        private Color excludedFill;
        private Color excludedStroke;

    }

}
