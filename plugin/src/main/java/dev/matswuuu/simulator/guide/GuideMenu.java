package dev.matswuuu.simulator.guide;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.config.GuideTransition;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.tutorial.ITutorialMenuModule;
import dev.matswuuu.wada.menu.tutorial.data.TutorialSettings;
import dev.matswuuu.wada.menu.tutorial.data.TutorialTopicData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
        for (GuideStage guideStage : getOrderedStages(guideConfig.get())) {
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

    /**
     * Stages are merged from several config files sorted by file name, so the list order is not the guide order.
     * Walks the stage graph breadth-first from the start stage following transitions in their configured order,
     * then appends stages unreachable from it in list order.
     */
    private List<GuideStage> getOrderedStages(GuideConfig config) {
        Map<String, GuideStage> stagesById = new LinkedHashMap<>();
        for (GuideStage stage : config.getStages()) {
            stagesById.putIfAbsent(stage.getId(), stage);
        }

        Set<String> visited = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        if (stagesById.containsKey(config.getStartStage())) {
            queue.add(config.getStartStage());
            visited.add(config.getStartStage());
        }
        while (!queue.isEmpty()) {
            GuideStage stage = stagesById.get(queue.poll());
            for (GuideTransition transition : stage.getNext()) {
                String targetId = transition.getStage();
                if (stagesById.containsKey(targetId) && visited.add(targetId)) {
                    queue.add(targetId);
                }
            }
        }
        visited.addAll(stagesById.keySet());

        return visited.stream()
                .map(stagesById::get)
                .toList();
    }

}
