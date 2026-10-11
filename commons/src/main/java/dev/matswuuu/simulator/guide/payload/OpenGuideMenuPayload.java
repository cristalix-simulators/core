package dev.matswuuu.simulator.guide.payload;

import dev.matswuuu.simulator.requirement.RequirementData;
import lombok.Data;

import java.util.List;

@Data
public class OpenGuideMenuPayload {

    private List<Stage> stages;
    private boolean skipped;

    @Data
    public static class Stage {

        private String displayName;
        private List<RequirementData> requirements;

    }

}
