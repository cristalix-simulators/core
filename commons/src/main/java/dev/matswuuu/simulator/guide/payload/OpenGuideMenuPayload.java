package dev.matswuuu.simulator.guide.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.requirement.RequirementData;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

@Data
public class OpenGuideMenuPayload {

    @SerializedName("stages")
    private List<Stage> stages;
    @SerializedName("skipped")
    private boolean skipped;

    @Data
    public static class Stage {

        @SerializedName("displayName")
        private String displayName;
        @SerializedName("requirements")
        private List<GuideRequirementData> requirements;
        @SerializedName("relativeTutorials")
        private Map<String, String> relativeTutorials;

    }

    @EqualsAndHashCode(callSuper = true)
    @Data
    public static class GuideRequirementData extends RequirementData {

        @SerializedName("explanation")
        private String explanation;

    }

}
