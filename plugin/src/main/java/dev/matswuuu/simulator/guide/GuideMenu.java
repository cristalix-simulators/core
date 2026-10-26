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
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.tutorial.ITutorialMenuModule;
import dev.matswuuu.wada.menu.tutorial.data.TutorialSettings;
import dev.matswuuu.wada.menu.tutorial.data.TutorialTopicData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class GuideMenu {

    private final ConfigSupplier<GuideConfig> guideConfig;
    private final GuideProgressService progressService;
    private final MessageService messageService;

    public GuideMenu(ConfigSupplier<GuideConfig> guideConfig,
                     GuideProgressService progressService,
                     MessageService messageService) {
        this.guideConfig = guideConfig;
        this.progressService = progressService;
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

            List<GuideRequirement> guideRequirements = guideStage.getRequirements();
            List<RequirementData> requirementsData = progressService.getRequirementsData(simulatorPlayer, guideStage);
            var requirements = IntStream.range(0, guideRequirements.size())
                    .mapToObj(index -> {
                        RequirementData requirementData = requirementsData.get(index);
                        var guideRequirementData = new OpenGuideMenuPayload.GuideRequirementData();
                        guideRequirementData.setDescription(requirementData.getDescription());
                        guideRequirementData.setRequired(requirementData.getRequired());
                        guideRequirementData.setCompleted(requirementData.getCompleted());
                        guideRequirementData.setProgress(requirementData.getProgress());
                        guideRequirementData.setExplanation(guideRequirements.get(index).getExplanation());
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
