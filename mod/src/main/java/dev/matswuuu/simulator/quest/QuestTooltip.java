package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.AbstractLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.render.tooltip.AbstractTooltip;
import gg.cristalix.enginex.render.util.GLUtils;

public class QuestTooltip extends AbstractTooltip<VerticalLayout> {

    private static final V3 MIN_SIZE = new V3(300, 0);
    public static final QuestTooltip INSTANCE = new QuestTooltip();

    static {
        // This runs on whichever thread first touches the class, and PostOverlay is main-thread owned:
        // a lazy singleton over a non-volatile field, whose constructor registers a render event.
        // Element resolved here, only the add deferred, so the lambda does not depend on class
        // initialisation still being in flight on the touching thread.
        VerticalLayout element = INSTANCE.getElement();
        Enginex.getMinecraft().execute(() -> PostOverlay.add(element));
    }

    private final Text nameText;
    private final CarvedRectangle nameCarved;
    private final VerticalLayout requirementsLayout;
    private final HorizontalLayout rewardsLayout;

    private final AbstractLayout<?> layout;

    /**
     * What {@link #lastContent} is compared against to decide whether {@link #setData} has new
     * content; null until the first update has rendered something.
     */
    private String lastContent;

    private QuestTooltip() {
        super(new VerticalLayout());

        this.nameText = new Text()
                .setScale(1.16)
                .setFont(Font.MINECRAFT_FIVE)
                .setPos(new V3(14, 14));
        this.nameCarved = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setColor(AbstractMenu.OVERLAY_BACKGROUND)
                .addChild(nameText);

        this.requirementsLayout = new VerticalLayout()
                .setSpacing(8);

        this.rewardsLayout = new HorizontalLayout()
                .setSpacing(8);

        this.layout = new VerticalLayout()
                .setSpacing(14)
                .setInset(14);

        element.setShadowSize(36)
                .setColor(AbstractMenu.OVERLAY_BORDER)
                .setEnabled(false)
                .addChild(nameCarved, layout);
    }

    public static void update(QuestMenuPayload.QuestData questData) {
        INSTANCE.setData(questData);
        INSTANCE.updateTooltipPosition(GLUtils.getMousePos());
    }

    private void setData(QuestMenuPayload.QuestData questData) {
        String content = buildContentKey(questData);
        if (content.equals(lastContent)) {
            return;
        }
        lastContent = content;

        nameText.setValue(questData.getDisplayName());

        requirementsLayout.clearChildren();
        for (RequirementData requirement : questData.getRequirements()) {
            RequirementDescription description = requirement.getDescription();
            Text text = new Text(SimulatorI18n.of(
                    SimulatorI18n.QUEST_REQUIREMENT_LINE,
                    description.getDisplayName(),
                    requirement.getProgressText()
            ));
            requirementsLayout.addChild(text);
        }

        rewardsLayout.clearChildren();
        for (QuestMenuPayload.Reward reward : questData.getRewards()) {
            CompoundDisplay displayElement = new CompoundDisplay()
                    .setSize(new V3(48, 48))
                    .setOriginAndAlign(Relative.CENTER)
                    .apply(reward.getDisplay());
            CarvedRectangle rewardElement = new CarvedRectangle()
                    .setColor(AbstractMenu.BACKGROUND_COLOR)
                    .setSize(new V3(64, 64))
                    .addChild(displayElement);
            rewardsLayout.addChild(rewardElement);
        }

        double x = Math.max(nameText.getScaledSizeX(), requirementsLayout.getSize().getX());
        x = Math.max(x, rewardsLayout.getSize().getX());
        x = Math.max(x, MIN_SIZE.getX());
        nameCarved.setSize(new V3(x + 28, nameText.getScaledSizeY() + 28));

        layout.clearChildren();
        layout.addChild(
                AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.QUEST_REQUIREMENTS), x, requirementsLayout),
                AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.QUEST_REWARDS), x, rewardsLayout)
        );
    }

    /**
     * Everything {@link #setData} renders, as one string: the name, each requirement line as
     * built, and each reward's {@link dev.matswuuu.simulator.visual.display.Display} by value.
     *
     * <p>Rebuilt from the payload rather than from the current children, so a payload that arrives
     * equal to the last one is recognised even though it is a different instance. The displays
     * carry the reward's own value-based {@code equals}, which is what the equality here relies on.
     */
    private static String buildContentKey(QuestMenuPayload.QuestData questData) {
        StringBuilder builder = new StringBuilder()
                .append(questData.getDisplayName());
        for (RequirementData requirement : questData.getRequirements()) {
            builder.append(requirement.getDescription().getDisplayName())
                    .append(requirement.getProgressText());
        }
        for (QuestMenuPayload.Reward reward : questData.getRewards()) {
            builder.append(reward.getDisplay());
        }
        return builder.toString();
    }

}
