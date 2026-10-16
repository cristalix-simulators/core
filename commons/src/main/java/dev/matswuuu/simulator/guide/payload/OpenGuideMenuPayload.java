package dev.matswuuu.simulator.guide.payload;

import dev.matswuuu.simulator.requirement.RequirementData;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

@Data
public class OpenGuideMenuPayload {

    private List<Stage> stages;
    private boolean skipped;

    @Data
    public static class Stage {

        private String displayName;
        private List<GuideRequirementData> requirements;
        private Map<String, String> relativeTutorials;

    }

    @EqualsAndHashCode(callSuper = true)
    @Data
    public static class GuideRequirementData extends RequirementData {

        private String explanation;

    }

}
