package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.config.GuideCategory;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Category;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.config.Requirement;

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
        List<GuideStage> stages = guideConfig.get().getStages();
        List<Category> categories = new ArrayList<>();
        for (GuideCategory guideCategory : guideConfig.get().getCategories()) {
            Category category = new Category();
            category.setDisplayName(guideCategory.getDisplayName());
            List<Stage> categoryStages = new ArrayList<>();
            for (String stageId : guideCategory.getStages()) {
                GuideStage guideStage = stages.stream()
                        .filter(stage -> stage.getId().equals(stageId))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "Unknown guide stage id: %s in category: %s".formatted(stageId, guideCategory.getDisplayName())));
                Stage stage = new Stage();
                stage.setDisplayName(guideStage.getDisplayName());
                List<OpenGuideMenuPayload.Requirement> requirements = new ArrayList<>();
                for (Requirement requirement : guideStage.getRequirements()) {
                    OpenGuideMenuPayload.Requirement requirementData = new OpenGuideMenuPayload.Requirement();
                    requirementData.setDescription(requirementService.getDescription(simulatorPlayer, requirement));
                    requirementData.setRequired(requirementService.getRequired(simulatorPlayer, requirement));
                    requirementData.setCompleted(requirementService.getCompleted(simulatorPlayer, requirement));
                    requirementData.setProgress(requirementService.getRequirementProgress(simulatorPlayer, requirement));
                    requirements.add(requirementData);
                }
                stage.setRequirements(requirements);
                categoryStages.add(stage);
            }
            category.setStages(categoryStages);
            categories.add(category);
        }

        OpenGuideMenuPayload payload = new OpenGuideMenuPayload();
        payload.setCategories(categories);
        messageService.send(simulatorPlayer.getPlayer(), "sim:guide-open-menu", payload);
    }

}
