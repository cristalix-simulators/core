package dev.matswuuu.simulator.guide.payload;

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

    private boolean visible;
    private String header;
    private String description;
    private String footer;
    private List<Content> contents = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Content {

        private String text;
        private int required;
        private int completed;
        private int type;

    }

}
