package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Data
public class GuideState {

    private String currentStageId;
    private Map<String, BigNumber> progress = new HashMap<>();
    private Set<String> completedStageIds = new HashSet<>();
    private boolean skipped;
    private boolean completed;

    public BigNumber getProgress(String requirementId) {
        return progress.getOrDefault(requirementId, BigNumber.ZERO);
    }

    public void addProgress(String requirementId, BigNumber value) {
        progress.merge(requirementId, value, BigNumber::add);
    }

    public void resetProgress(String requirementId) {
        progress.remove(requirementId);
    }

    public boolean isStageCompleted(String stageId) {
        return completedStageIds.contains(stageId);
    }

    public void markStageCompleted(String stageId) {
        completedStageIds.add(stageId);
    }

}
