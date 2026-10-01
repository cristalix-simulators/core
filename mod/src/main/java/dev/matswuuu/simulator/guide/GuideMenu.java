package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.element.details.DetailsContentSelectedEvent;
import dev.matswuuu.simulator.element.details.DetailsElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload;
import dev.matswuuu.simulator.guide.payload.OpenGuideMenuPayload.Stage;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.util.Description;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

public class GuideMenu extends AbstractMenu {

    private VerticalScrollView<VerticalLayout> stagesScroll;
    private Button skipGuideButton;
    private Button startGuideButton;

    private ProgressBar progressBar;
    private VerticalLayout textLayout;
    private DetailsElement activeDetails;

    public GuideMenu() {
        CarvedRectangle leftBlock = leftBlock();
        CarvedRectangle rightBlock = rightBlock();
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);

        getRootElement()
                .addChild(layout);
        setHeader("Обучение");
    }

    private CarvedRectangle leftBlock() {
        this.stagesScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(422 - 28 - 14, 606 - 28 - 14 - 38))
                .setPos(new V3(14, 14));
        stagesScroll.getBar().setColor(Palette.GREY_DARK_62);
        stagesScroll.getHandle().setColor(Palette.GREY_62);
        stagesScroll.getLayout().setSpacing(10);

        V3 buttonSize = new V3(422 - 28, 38);
        this.skipGuideButton = new Button("Пропустить обучение")
                .setButtonColorInstant(ButtonColor.RED)
                .setSize(buttonSize)
                .setPos(new V3(0, -14))
                .setOriginAndAlign(Relative.BOTTOM);
        this.startGuideButton = new Button("Начать обучение")
                .setSize(buttonSize)
                .setPos(new V3(0, -14))
                .setOriginAndAlign(Relative.BOTTOM);

        skipGuideButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            confirm("Вы уверены, что хотите пропустить обучение?", confirmed -> {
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
        this.textLayout = new VerticalLayout()
                .setSpacing(10);

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(14)
                .setPos(new V3(14, 14))
                .addChild(progressBar, textLayout);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(808, 606))
                .addChild(layout);
    }

    private String getEmoji(double progress) {
        return progress >= 1 ? "§a\uE3F2§r" : "§c\uE3FB§r";
    }

    public void setStages(List<Stage> stages) {
        stagesScroll.clearChildren();
        activeDetails = null;

        boolean completed = isGuideCompleted(stages);
        setGuideInProgress(!completed);

        boolean opened = false;
        for (Stage stage : stages) {
            DetailsElement details = createDetails();
            stagesScroll.addChild(details);
            setSummaryElement(stage, details);

            Rectangle line = new Rectangle()
                    .setSize(new V3(422 - 28 - 14 - details.getInset().getX() * 2, 2))
                    .setColor(Palette.GRAY_62);
            details.addContent(line);

            for (RequirementData requirement : stage.getRequirements()) {
                addContentElement(requirement, details);

                if (!opened && requirement.getProgress() < 1) {
                    opened = true;
                    selectRequirement(requirement);
                }
            }
        }

        if (!opened) {
            selectRequirement(stages.get(0).getRequirements().get(0));
        }
    }

    private DetailsElement createDetails() {
        DetailsElement details = new DetailsElement();
        details.setInset(10);
        details.setColor(AbstractMenu.BACKGROUND_COLOR);
        details.setToggleOnClick(false);
        details.setOnSummaryClick(wasOpen -> {
            if (wasOpen && activeDetails == details) {
                details.setOpen(false);
            } else {
                if (!wasOpen) {
                    details.setOpen(true);
                }
                activateDetails(details);
            }
        });
        return details;
    }

    private static void setSummaryElement(Stage stage, DetailsElement details) {
        long completedRequirements = stage.getRequirements().stream()
                .filter(requirement -> requirement.getProgress() >= 1)
                .count();
        int totalRequirements = stage.getRequirements().size();

        Text stageNameText = new Text(stage.getDisplayName())
                .setFont(Font.MINECRAFT_FIVE)
                .setOriginAndAlign(Relative.LEFT);
        Text requirementsText = new Text(String.format("%s/%s", completedRequirements, totalRequirements))
                .setColor(MinecraftColor.MINECRAFT_7)
                .setOriginAndAlign(Relative.RIGHT);
        Container summaryContainer = new Container()
                .setSize(new V3(422 - 28 - 14 - (16 + 8) - details.getInset().getX() * 2, 16))
                .addChild(stageNameText, requirementsText);
        details.setSummary(summaryContainer);
    }

    private void addContentElement(RequirementData requirement, DetailsElement details) {
        RequirementDescription description = requirement.getDescription();
        Text requirementText = new Text(getEmoji(requirement.getProgress()) + " " + description.getDisplayName())
                .setClientAutoSkip((details.getSizeX() - details.getInset().getX() * 2) / 2);
        requirementText.registerEvent(HoverEvent.class, event -> {
            if (details.getSelectedContent() == requirementText) {
                return;
            }
            boolean hover = event.isHover();
            SimpleAnimation.playColor(
                    requirementText,
                    hover ? Palette.BLUE_LIGHT : Palette.WHITE,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    hover ? Animation.DEFAULT_OUT_ANIMATION : Animation.DEFAULT_IN_ANIMATION
            );
        });
        requirementText.registerEvent(DetailsContentSelectedEvent.class, event -> {
            requirementText.setColor(event.isSelected() ? Palette.BLUE : (requirementText.isHover() ? Palette.BLUE_LIGHT : Palette.WHITE));
            selectRequirement(requirement);
        });
        details.addContent(requirementText);
    }

    private void selectRequirement(RequirementData requirement) {
        double progress = requirement.getProgress();
        progressBar.setProgressInstant(progress);
        progressBar.setText(((int) (progress * 100)) + "%");

        RequirementDescription description = requirement.getDescription();

        textLayout.clearChildren();
//        description.getText().forEach((title, text) -> {
//            Text titleTextElement = new Text(title)
//                    .setFont(Font.MINECRAFT_FIVE)
//                    .setColor(MinecraftColor.MINECRAFT_7)
//                    .setScale(1.24);
//            Text textElement = new Text(text);
//
//            VerticalLayout layout = new VerticalLayout()
//                    .setSpacing(8)
//                    .addChild(titleTextElement, textElement);
//            textLayout.addChild(layout);
//        });
    }

    private void activateDetails(DetailsElement details) {
        if (activeDetails == details) {
            return;
        }
        if (activeDetails != null) {
            activeDetails.setOutlineForced(false);
            activeDetails.selectContent(null);
        }
        activeDetails = details;
        details.setOutlineForced(null);
    }

    public void setStages(List<Stage> stages, boolean guideInProgress) {
        setStages(stages);
        setGuideInProgress(guideInProgress);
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

    private static boolean isGuideCompleted(List<Stage> stages) {
        if (stages.isEmpty()) {
            return false;
        }
        return stages.stream()
                .flatMap(stage -> stage.getRequirements().stream())
                .allMatch(requirement -> requirement.getProgress() >= 1);
    }

}
