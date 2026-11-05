package dev.matswuuu.simulator.guide.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuideHudPayload {

    public static final String CHANNEL = "sim:guide-hud";

    @SerializedName("visible")
    private boolean visible;
    @SerializedName("header")
    private String header;
    @SerializedName("description")
    private String description;
    @SerializedName("footer")
    private String footer;
    @SerializedName("contents")
    private List<Content> contents = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Content {

        @SerializedName("text")
        private String text;
        @SerializedName("required")
        private int required;
        @SerializedName("completed")
        private int completed;
        @SerializedName("type")
        private int type;

    }

}
