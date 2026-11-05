package dev.matswuuu.simulator.menu;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class MenuBackgroundSettings {

    @SerializedName("backgroundTexture")
    private String backgroundTexture;
    @SerializedName("backgroundMode")
    private String backgroundMode;
    @SerializedName("backgroundParallax")
    private double backgroundParallax;
    @SerializedName("backgroundWidth")
    private int backgroundWidth;
    @SerializedName("backgroundHeight")
    private int backgroundHeight;
    @SerializedName("dottedBackground")
    private boolean dottedBackground;

    @SerializedName("minScale")
    private double minScale;
    @SerializedName("maxScale")
    private double maxScale;

    @SerializedName("decorDisplays")
    private List<Display> decorDisplays;
    @SerializedName("decorCount")
    private int decorCount;
    @SerializedName("decorFrames")
    private int decorFrames;

    @SerializedName("linkColors")
    private LinkColors linkColors;

    @SerializedName("list")
    private QuestList list;

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class QuestList {

        @SerializedName("selectedColor")
        private Integer selectedColor;
        @SerializedName("selectedScale")
        private double selectedScale;

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class LinkColors {

        @SerializedName("lockedFill")
        private Integer lockedFill;
        @SerializedName("lockedStroke")
        private Integer lockedStroke;
        @SerializedName("availableFill")
        private Integer availableFill;
        @SerializedName("availableStroke")
        private Integer availableStroke;
        @SerializedName("unlockedFill")
        private Integer unlockedFill;
        @SerializedName("unlockedStroke")
        private Integer unlockedStroke;
        @SerializedName("excludedFill")
        private Integer excludedFill;
        @SerializedName("excludedStroke")
        private Integer excludedStroke;

    }

}
