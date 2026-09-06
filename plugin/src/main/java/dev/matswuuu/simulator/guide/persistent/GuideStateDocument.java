package dev.matswuuu.simulator.guide.persistent;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class GuideStateDocument {

    private String currentStageId;
    private Map<String, BigNumber> progress = new HashMap<>();
    private boolean skipped;

    public static GuideStateDocument from(GuideState guideState) {
        GuideStateDocument document = new GuideStateDocument();
        document.setCurrentStageId(guideState.getCurrentStageId());
        document.setProgress(new HashMap<>(guideState.getProgress()));
        document.setSkipped(guideState.isSkipped());
        return document;
    }

    public static GuideState to(GuideStateDocument document) {
        GuideState guideState = new GuideState();
        guideState.setCurrentStageId(document.getCurrentStageId());
        guideState.setProgress(document.getProgress() == null
                ? new HashMap<>()
                : new HashMap<>(document.getProgress()));
        guideState.setSkipped(document.isSkipped());
        return guideState;
    }

}
