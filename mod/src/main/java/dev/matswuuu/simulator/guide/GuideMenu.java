package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.tutorial.TutorialModal;
import dev.matswuuu.simulator.tutorial.TutorialService;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseLeftReleaseEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.List;

public class GuideMenu extends AbstractMenu {

    private VerticalScrollView<VerticalLayout> stagesScroll;
    private Button skipGuideButton;
    private Button startGuideButton;

    private ProgressBar progressBar;
    private VerticalLayout relativeTutorialsLayout;
    private VerticalScrollView<VerticalLayout> contentScroll;

    private Button selectedButton;

    public GuideMenu() {
        CarvedRectangle leftBlock = leftBlock();
        CarvedRectangle rightBlock = rightBlock();
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);

        addModals(new TutorialModal());
        getRootElement()
                .addChild(layout);
        setHeader(SimulatorI18n.of(SimulatorI18n.GUIDE_TITLE));
    }

    private CarvedRectangle leftBlock() {
        this.stagesScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(422 - 28 - 14, 606 - 28 - 14 - 38))
                .setPos(new V3(14, 14));
        stagesScroll.getBar().setColor(AbstractMenu.SCROLL_BAR);
        stagesScroll.getHandle().setColor(AbstractMenu.SCROLL_HANDLE);
        stagesScroll.getLayout().setSpacing(10);

        V3 buttonSize = new V3(422 - 28, 38);
        this.skipGuideButton = new Button(SimulatorI18n.of(SimulatorI18n.GUIDE_SKIP))
                .setButtonColorInstant(AbstractMenu.DANGER_BUTTON)
                .setSize(buttonSize)
                .setPos(new V3(0, -14))
                .setOriginAndAlign(Relative.BOTTOM);
        this.startGuideButton = new Button(SimulatorI18n.of(SimulatorI18n.GUIDE_START))
                .setSize(buttonSize)
                .setPos(new V3(0, -14))
                .setOriginAndAlign(Relative.BOTTOM);

        skipGuideButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            confirm(SimulatorI18n.of(SimulatorI18n.GUIDE_SKIP_CONFIRM), confirmed -> {
                if (confirmed) {
                    Enginex.getChat().sendChatMessage("/guide skip");
                    close();
                }
            });
        });
        startGuideButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            Enginex.getChat().sendChatMessage("/guide start");
            close();
        });
        setGuideInProgress(true);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(422, 606))
                .addChild(stagesScroll, skipGuideButton, startGuideButton);
    }

    private CarvedRectangle rightBlock() {
        this.progressBar = new ProgressBar()
                .setSize(new V3(808 - 28, 32));
        BlockElement<ProgressBar> progressBarBlock =
                AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.GUIDE_PROGRESS), 808 - 28, progressBar);
        progressBarBlock.setPos(new V3(14, 14));

        this.relativeTutorialsLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);

        this.contentScroll = new VerticalScrollView<>(VerticalLayout.class);
        contentScroll.getBar().setEnabled(false);
        contentScroll.getLayout().setSpacing(14);

        BlockElement<VerticalScrollView<VerticalLayout>> contentScrollBlock =
                AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.GUIDE_STAGES), 808 - 28, contentScroll);
        contentScrollBlock.setPos(new V3(14, progressBarBlock.getPosY() + progressBarBlock.getSizeY() + 14));

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(808, 606))
                .addChild(progressBarBlock, contentScrollBlock, relativeTutorialsLayout);
    }

    public void setStages(List<Stage> stages) {
        stagesScroll.clearChildren();

        boolean completed = stages.stream()
                .flatMap(stage1 -> stage1.getRequirements().stream())
                .allMatch(requirement1 -> requirement1.getProgress() >= 1);
        setGuideInProgress(!completed);

        boolean opened = false;
        for (Stage stage : stages) {
            long completedRequirements = stage.getRequirements().stream()
                    .filter(requirement -> requirement.getProgress() >= 1)
                    .count();
            int totalRequirements = stage.getRequirements().size();

            Text stageNameText = new Text(stage.getDisplayName())
                    .setFont(Font.MINECRAFT_FIVE)
                    .setPos(new V3(10, 0))
                    .setOriginAndAlign(Relative.LEFT);
            Text requirementsText = new Text(String.format("%s/%s", completedRequirements, totalRequirements))
                    .setColor(AbstractMenu.TEXT_HINT)
                    .setPos(new V3(-10, 0))
                    .setOriginAndAlign(Relative.RIGHT);
            Button button = new Button()
                    .setButtonColor(AbstractMenu.SELECTABLE_BUTTON)
                    .setSize(new V3(422 - 28 - 14, 38))
                    .addChild(stageNameText, requirementsText);
            button.registerEvent(ButtonLeftActionEvent.class, event -> selectStage(button, stage));

            stagesScroll.addChild(button);

            for (RequirementData requirement : stage.getRequirements()) {
                if (!opened && requirement.getProgress() < 1) {
                    opened = true;
                    selectStage(button, stage);
                }
            }
        }

        if (!opened) {
            selectStage((Button) stagesScroll.getChild(0), stages.get(0));
        }
    }

    private void selectStage(Button button, Stage stage) {
        if (selectedButton != null) {
            selectedButton.setActiveInstant(true);
        }
        selectedButton = button;
        button.setActiveInstant(false);

        double totalProgress = stage.getRequirements().stream()
                .mapToDouble(RequirementData::getProgress)
                .sum();

        double progress = totalProgress / stage.getRequirements().size();
        progressBar.setProgressInstant(progress);
        progressBar.setText(NumberUtils.formatPercent(progress) + "%");

        contentScroll.clearChildren();
        for (OpenGuideMenuPayload.GuideRequirementData requirement : stage.getRequirements()) {
            RequirementDescription description = requirement.getDescription();
            Text requirementText = new Text();

            if (requirement.getRequired().equals(1)) {
                requirementText.setValue(SimulatorI18n.of(
                        SimulatorI18n.GUIDE_REQUIREMENT_EMOJI,
                        requirement.getEmoji(),
                        description.getDisplayName()
                ));
            } else {
                requirementText.setValue(SimulatorI18n.of(
                        SimulatorI18n.GUIDE_REQUIREMENT_PROGRESS,
                        requirement.getEmoji(),
                        description.getDisplayName(),
                        requirement.getProgressText()
                ));
            }

            Text descriptionText = new Text(requirement.getExplanation())
                    .setClientAutoSkip((808 - 28 - 10 * 2) / 2D)
                    .setColor(MinecraftColor.MINECRAFT_7);

            VerticalLayout requirementLayout = new VerticalLayout()
                    .setInset(10)
                    .setSpacing(10)
                    .addChild(requirementText, descriptionText);
            CarvedRectangle requirementCarved = new CarvedRectangle()
                    .setColor(AbstractMenu.BACKGROUND_COLOR)
                    .setSize(new V3(808 - 28, requirementLayout.getSizeY()))
                    .addChild(requirementLayout);

            contentScroll.addChild(requirementCarved);
        }

        relativeTutorialsLayout.clearChildren();
        stage.getRelativeTutorials().forEach((topicId, title) -> {
            Text titleText = new Text("\uE3F9 " + TextUtil.getLocalizedText(title))
                    .setTooltip(SimulatorI18n.of(SimulatorI18n.GUIDE_OPEN_DETAILS));
            titleText.registerEvent(HoverEvent.class, event ->
                SimpleAnimation.playColor(
                        titleText,
                        event.isHover() ? AbstractMenu.ACCENT_HOVER : AbstractMenu.TEXT_PRIMARY,
                        Animation.DEFAULT_ANIMATION_SPEED,
                        event.isHover() ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION
                )
            );
            titleText.registerEvent(MouseLeftReleaseEvent.class, event ->
                    TutorialService.get().open(topicId, true)
            );
            relativeTutorialsLayout.addChild(titleText);
        });

        contentScroll.setSize(new V3(
                808 - 28,
                606
                        - 14
                        - (16 + 8 + progressBar.getSizeY())
                        - 14
                        - (16 + 8)
                        - 14
                        - relativeTutorialsLayout.getSizeY()
                        - 14
        ));
    }

    public void setGuideInProgress(boolean inProgress) {
        skipGuideButton.setEnabled(inProgress);
        startGuideButton.setEnabled(!inProgress);
    }

    public void setSkipped(boolean skipped) {
        if (skipped) {
            setGuideInProgress(false);
        }
    }

}
