package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Resolves the progress of guide stage requirements, which are completed one by one in config order.
 *
 * <p>The current requirement is the first one of the stage that is not completed. The requirements after it are
 * locked: they are shown as not started, and only the current requirement takes progress.
 */
public class GuideProgressService {

    private final RequirementService requirementService;

    public GuideProgressService(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    /**
     * Returns the index of the first requirement of {@code stage} that is not completed, or the requirement count
     * if every requirement is completed.
     */
    public int getCurrentRequirementIndex(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        List<GuideRequirement> requirements = stage.getRequirements();
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        for (int index = 0; index < requirements.size(); index++) {
            if (!requirementService.isRequirementCompleted(context, requirements.get(index).getRequirement())) {
                return index;
            }
        }
        return requirements.size();
    }

    public Optional<GuideRequirement> getCurrentRequirement(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        List<GuideRequirement> requirements = stage.getRequirements();
        int index = getCurrentRequirementIndex(simulatorPlayer, stage);
        return index < requirements.size()
                ? Optional.of(requirements.get(index))
                : Optional.empty();
    }

    /**
     * Returns the data of every requirement of {@code stage} in config order, with the locked requirements of the
     * current stage shown as not started. Completed stages display their recorded completion even when a
     * requirement depends on resources the player has since spent.
     */
    public List<RequirementData> getRequirementsData(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        GuideState guideState = simulatorPlayer.getGuideState();
        boolean currentStage = Objects.equals(stage.getId(), guideState.getCurrentStageId());
        boolean completedStage = !currentStage && guideState.isStageCompleted(stage.getId());
        int currentIndex = currentStage
                ? getCurrentRequirementIndex(simulatorPlayer, stage)
                : stage.getRequirements().size();

        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        List<RequirementData> data = new ArrayList<>();
        for (int index = 0; index < stage.getRequirements().size(); index++) {
            GuideRequirement requirement = stage.getRequirements().get(index);
            RequirementData requirementData = requirementService.getRequirementData(context, requirement.getRequirement());
            if (index > currentIndex) {
                requirementData.setCompleted(BigNumber.ZERO);
                requirementData.setProgress(0);
            } else if (completedStage || requirementData.getProgress() >= 1) {
                requirementData.setCompleted(requirementData.getRequired());
                requirementData.setProgress(1);
            }
            data.add(requirementData);
        }
        return data;
    }

}
