package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.tutorial.ITutorialMenuModule;
import dev.matswuuu.wada.menu.tutorial.data.TutorialSettings;
import dev.matswuuu.wada.menu.tutorial.data.TutorialTopicData;
import jakarta.validation.constraints.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class GuideMenu {

    private final ConfigSupplier<GuideConfig> guideConfig;
    private final RequirementService requirementService;
    private final MessageService messageService;

    public GuideMenu(ConfigSupplier<GuideConfig> guideConfig,
                     RequirementService requirementService,
                     MessageService messageService) {
        this.guideConfig = guideConfig;
        this.requirementService = requirementService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        ITutorialMenuModule tutorialMenu = WadaAddons.get().getMenuManager().getTutorialMenu();
        TutorialSettings tutorialSettings = tutorialMenu.getTutorialSettings();
        assert tutorialSettings != null;

        List<Stage> stages = new ArrayList<>();
        for (GuideStage guideStage : guideConfig.get().getStages()) {
            if (guideStage.isHidden()) continue;

            Stage stage = new Stage();
            stage.setDisplayName(guideStage.getDisplayName());

            GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, guideStage);
            var requirements = guideStage.getRequirements().stream()
                    .map(requirement -> {
                        RequirementData requirementData = requirementService.getRequirementData(context, requirement.getRequirement());
                        var guideRequirementData = new OpenGuideMenuPayload.GuideRequirementData();
                        guideRequirementData.setDescription(requirementData.getDescription());
                        guideRequirementData.setRequired(requirementData.getRequired());
                        guideRequirementData.setCompleted(requirementData.getCompleted());
                        guideRequirementData.setCompleted(guideRequirementData.getCompleted());
                        guideRequirementData.setExplanation(requirement.getExplanation());
                        return guideRequirementData;
                    })
                    .toList();
            stage.setRequirements(requirements);

            Map<String, String> relativeTutorials = guideStage.getRelativeTutorials().stream()
                    .map(tutorialSettings::getTopic)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(TutorialTopicData::getId, TutorialTopicData::getTitle));
            stage.setRelativeTutorials(relativeTutorials);

            stages.add(stage);
        }

        OpenGuideMenuPayload payload = new OpenGuideMenuPayload();
        payload.setStages(stages);
        payload.setSkipped(simulatorPlayer.getGuideState().isSkipped());
        messageService.send(simulatorPlayer.getPlayer(), "sim:guide-open-menu", payload);
    }

}
