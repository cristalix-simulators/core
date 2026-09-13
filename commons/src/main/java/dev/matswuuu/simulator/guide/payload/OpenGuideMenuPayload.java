package dev.matswuuu.simulator.guide.payload;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.Description;
import lombok.Data;

import java.util.List;

@Data
public class OpenGuideMenuPayload {

    private List<Stage> stages;
    private boolean skipped;

    @Data
    public static class Stage {

        private String displayName;
        private List<Requirement> requirements;

    }

    @Data
    public static class Requirement {

        private Description description;
        private BigNumber required;
        private BigNumber completed;
        private double progress;

    }

}
