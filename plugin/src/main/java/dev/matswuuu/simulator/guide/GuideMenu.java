package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;

import java.util.ArrayList;
import java.util.List;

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
        List<Stage> stages = new ArrayList<>();
        for (GuideStage guideStage : guideConfig.get().getStages()) {
            Stage stage = new Stage();
            stage.setDisplayName(guideStage.getDisplayName());

            GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, guideStage);
            stage.setRequirements(requirementService.getRequirementsData(context, guideStage.getRequirements()));

            stages.add(stage);
        }

        OpenGuideMenuPayload payload = new OpenGuideMenuPayload();
        payload.setStages(stages);
        payload.setSkipped(simulatorPlayer.getGuideState().isSkipped());
        messageService.send(simulatorPlayer.getPlayer(), "sim:guide-open-menu", payload);
    }

}
