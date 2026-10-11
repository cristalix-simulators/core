package dev.matswuuu.simulator.guide.persistent;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Data
public class GuideStateDocument {

    private String currentStageId;
    private Map<String, BigNumber> progress = new HashMap<>();
    private Set<String> completedStageIds = new HashSet<>();
    private boolean skipped;
    private boolean completed;

    public static GuideStateDocument from(GuideState guideState) {
        GuideStateDocument document = new GuideStateDocument();
        document.setCurrentStageId(guideState.getCurrentStageId());
        document.setProgress(new HashMap<>(guideState.getProgress()));
        document.setCompletedStageIds(new HashSet<>(guideState.getCompletedStageIds()));
        document.setSkipped(guideState.isSkipped());
        document.setCompleted(guideState.isCompleted());
        return document;
    }

    public static GuideState to(GuideStateDocument document) {
        GuideState guideState = new GuideState();
        guideState.setCurrentStageId(document.getCurrentStageId());
        guideState.setProgress(document.getProgress() == null
                ? new HashMap<>()
                : new HashMap<>(document.getProgress()));
        guideState.setCompletedStageIds(document.getCompletedStageIds() == null
                ? new HashSet<>()
                : new HashSet<>(document.getCompletedStageIds()));
        guideState.setSkipped(document.isSkipped());
        guideState.setCompleted(document.isCompleted());
        return guideState;
    }

}
