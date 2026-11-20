package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import gg.cristalix.enginex.util.TextUtil;
import java.util.concurrent.TimeUnit;

public class RebirthMenu extends AbstractMenu {

    private final Text previousRebirthText;
    private final Text nextRebirthText;
    private final ProgressBar progressBar;

    private final Flex requirementsLayout;
    private final VerticalLayout requirementsGroup;

    private final VerticalLayout rewardsLayout;
    private final VerticalLayout rewardsGroup;

    private final Text cannotRebornText;
    private final Button rebornButton;

    private final UIHintElement mainRequirementHint;
    private final UIHintElement requirementsHint;
    private final UIHintElement rewardsHint;
    private final UIHintElement rebornHint;
    private final UIHintElement talentTreeHint;
    private final TutorialSequence tutorialSequence;

    public RebirthMenu() {
        this.previousRebirthText = new Text()
                .setPos(new V3(4, 0))
                .setOriginAndAlign(Relative.LEFT);
        this.nextRebirthText = new Text()
                .setPos(new V3(-4, 0))
                .setOriginAndAlign(Relative.RIGHT);
        Container rebirthTextContainer = new Container()
                .setSize(new V3(518, 16))
                .addChild(previousRebirthText, nextRebirthText);

        this.progressBar = new ProgressBar()
                .setSize(new V3(518, 30));

        VerticalLayout progressLayout = new VerticalLayout()
                .setSpacing(8)
                .addChild(rebirthTextContainer, progressBar);

        this.requirementsLayout = new Flex(LayoutPriority.HORIZONTAL, 518)
                .setSpacing(10);
        this.requirementsGroup = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(getTitleElement(SimulatorI18n.of(SimulatorI18n.REBIRTH_REQUIREMENTS), 518), requirementsLayout);

        this.rewardsLayout = new VerticalLayout();
        Mask rewardsMask = new Mask()
                .setCarveSize(2)
                .setOutlineColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(rewardsLayout);
        rewardsLayout.registerEvent(LayoutRescaleEvent.class, event -> rewardsMask.setSize(rewardsLayout.getSize()));
        this.rewardsGroup = new VerticalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(getTitleElement(SimulatorI18n.of(SimulatorI18n.REBIRTH_REWARDS), 518), rewardsMask);

        this.cannotRebornText = new Text(SimulatorI18n.of(SimulatorI18n.REBIRTH_REQUIREMENTS_NOT_MET));
        this.rebornButton = new Button()
                .setText(SimulatorI18n.of(SimulatorI18n.REBIRTH_BUTTON))
                .setButtonColor(AbstractMenu.SUCCESS_BUTTON)
                .setSize(new V3(254, 38));
        rebornButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            MessageService.get().sendJson("sim:reborn", null);
            close();
        });
        Button rewardTreeButton = new Button(SimulatorI18n.of(SimulatorI18n.REBIRTH_TALENT_TREE))
                .setButtonColor(AbstractMenu.FEATURE_BUTTON)
                .setSize(new V3(254, 38));
        rewardTreeButton.registerEvent(ButtonLeftActionEvent.class, event ->
                MessageService.get().sendJson("sim:reborn-tree-r", null)
        );
        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(rebornButton, rewardTreeButton);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(progressLayout, requirementsGroup, rewardsGroup, cannotRebornText, buttonLayout);

        this.mainRequirementHint = new UIHintElement("main-requirement")
                .setText(SimulatorI18n.of(SimulatorI18n.REBIRTH_TUTORIAL_MAIN_REQUIREMENT))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(progressLayout);
        this.requirementsHint = new UIHintElement("requirements")
                .setText(SimulatorI18n.of(SimulatorI18n.REBIRTH_TUTORIAL_REQUIREMENTS))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(requirementsGroup);
        this.rewardsHint = new UIHintElement("rewards")
                .setText(SimulatorI18n.of(SimulatorI18n.REBIRTH_TUTORIAL_REWARDS))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(rewardsGroup);
        this.rebornHint = new UIHintElement("reborn")
                .setText(SimulatorI18n.of(SimulatorI18n.REBIRTH_TUTORIAL_REBIRTH))
                .setTextOriginAndAlign(Relative.TOP, Relative.BOTTOM)
                .follow(rebornButton);
        this.talentTreeHint = new UIHintElement("talent-tree")
                .setText(SimulatorI18n.of(SimulatorI18n.REBIRTH_TUTORIAL_TALENT_TREE))
                .setTextOriginAndAlign(Relative.TOP, Relative.BOTTOM)
                .follow(rewardTreeButton);

        Wrapper content = new Wrapper(layout);
        content.addChild(mainRequirementHint, requirementsHint, rewardsHint, rebornHint, talentTreeHint);
        getRootElement().addChild(content);
        setHeader(SimulatorI18n.of(SimulatorI18n.REBIRTH_TITLE));

        this.tutorialSequence = new TutorialSequence("rebirth-menu");
        bindHints();
        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);
    }

    @Override
    public void open() {
        bindHints();
        super.open();
    }

    /**
     * Leaves the additional requirements and rewards steps out while their groups are hidden, so
     * the sequence never highlights an empty block.
     */
    private void bindHints() {
        tutorialSequence.clearHints();
        tutorialSequence.addHint(mainRequirementHint);
        if (requirementsGroup.isEnabled()) {
            tutorialSequence.addHint(requirementsHint);
        }
        if (rewardsGroup.isEnabled()) {
            tutorialSequence.addHint(rewardsHint);
        }
        tutorialSequence.addHint(rebornHint, talentTreeHint);
    }

    private VerticalLayout createRequirement(String displayName, boolean completed) {
        String emoji = completed ? "\uE0EB" : "\uE0EC";
        Text textElement = new Text(emoji + " " + TextUtil.getLocalizedText(displayName));
        return new VerticalLayout()
                .setInset(6)
                .setCarveSize(2)
                .setColor(completed ? AbstractMenu.SUCCESS_MUTED : AbstractMenu.DANGER_MUTED)
                .addChild(textElement);
    }

    private Rectangle createReward(String text, String value) {
        Text leftText = new Text(text)
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT);
        Text rightText = new Text(value)
                .setPos(new V3(-8, 0))
                .setOriginAndAlign(Relative.RIGHT);
        return new Rectangle()
                .setColor(requirementsLayout.getChildCount() % 2 == 0 ? AbstractMenu.SURFACE_MUTED : AbstractMenu.ROW_BACKGROUND)
                .setSize(new V3(518, 28))
                .addChild(leftText, rightText);
    }

    public void setCurrentRebirth(int rebirth) {
        previousRebirthText.setValue(NumberUtils.isRoman(rebirth)
                ? NumberUtils.toRoman(rebirth) : "");
        nextRebirthText.setValue(NumberUtils.isRoman(rebirth + 1)
                ? NumberUtils.toRoman(rebirth + 1) : "MAX");
    }

    public void setMainRequirement(RequirementData requirementData, long timeLeft) {
        RequirementDescription description = requirementData.getDescription();
        String text = SimulatorI18n.of(
                SimulatorI18n.REBIRTH_MAIN_REQUIREMENT,
                description.getDisplayName(),
                requirementData.getCompleted().getFormatted(),
                requirementData.getRequired().getFormatted()
        );
        if (timeLeft > 0) {
            text = SimulatorI18n.of(
                    SimulatorI18n.REBIRTH_MAIN_REQUIREMENT_TIMER,
                    description.getDisplayName(),
                    requirementData.getCompleted().getFormatted(),
                    requirementData.getRequired().getFormatted(),
                    TimeUtils.formatDuration(TimeUnit.MILLISECONDS, timeLeft)
            );
        }
        progressBar.setText(text);
        progressBar.setProgressInstant(requirementData.getProgress());
    }

    public void addRequirement(RequirementData requirementData) {
        requirementsLayout.addChild(createRequirement(
                requirementData.getDescription().getDisplayName(),
                requirementData.getProgress() >= 1
        ));
        requirementsGroup.setEnabled(true);
    }

    public void clearRequirements() {
        requirementsLayout.clearChildren();
        requirementsGroup.setEnabled(false);
    }

    public void addReward(String displayName, String displayValue) {
        rewardsLayout.addChild(createReward(displayName, displayValue));
        rewardsGroup.setEnabled(true);
    }

    public void clearRewards() {
        rewardsLayout.clearChildren();
        rewardsGroup.setEnabled(false);
    }

    public void setCanReborn(boolean canReborn) {
        rebornButton.setActiveInstant(canReborn);
        cannotRebornText.setEnabled(!canReborn);
    }

}
