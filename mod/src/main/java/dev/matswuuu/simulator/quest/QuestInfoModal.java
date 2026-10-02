package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Reward;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.util.Description;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

public class QuestInfoModal extends AbstractModal {

    private static final double WIDTH = 450;

    private final VerticalLayout requirementLayout;
    private final HorizontalLayout rewardLayout;

    public QuestInfoModal() {
        this.requirementLayout = new VerticalLayout();
        this.rewardLayout = new HorizontalLayout()
                .setSpacing(10);

        Mask requirementMask = new Mask()
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .addChild(requirementLayout);
        requirementLayout.registerEvent(LayoutRescaleEvent.class,
                event -> requirementMask.setSize(requirementLayout.getSize()));

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        AbstractMenu.getBlock("Требования", WIDTH, requirementMask),
                        AbstractMenu.getBlock("Награды за выполнение", WIDTH, rewardLayout)
                );
        root.addChild(layout);
    }

    /**
     * Fills the modal with a quest. Both blocks are rebuilt from scratch, so the one instance
     * the menu keeps can be reopened on a different quest without carrying anything over.
     */
    public void setData(QuestData quest) {
        setRequirements(quest.getRequirements());
        setRewards(quest.getRewards());
        setHeader(quest.getDisplayName());
    }

    private void setRequirements(List<RequirementData> requirements) {
        requirementLayout.clearChildren();
        for (RequirementData requirement : requirements) {
            int index = requirementLayout.getChildCount();

            RequirementDescription description = requirement.getDescription();
            Text keyText = new Text(description.getDisplayName())
                    .setPos(new V3(14, 0))
                    .setOriginAndAlign(Relative.LEFT);
            Text valueText = new Text(requirement.getProgressText())
                    .setPos(new V3(-14, 0))
                    .setOriginAndAlign(Relative.RIGHT);
            Rectangle entry = new Rectangle()
                    .setSize(new V3(WIDTH, 32))
                    .setColor(index % 2 == 0 ? Palette.GRAY_DARK_62 : Palette.GRAY_62)
                    .addChild(keyText, valueText);
            requirementLayout.addChild(entry);
        }
    }

    private void setRewards(List<Reward> rewards) {
        rewardLayout.clearChildren();
        for (Reward reward : rewards) {
            rewardLayout.addChild(rewardIcon(reward));
        }
    }

    private static CarvedRectangle rewardIcon(Reward reward) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(48, 48))
                .setOriginAndAlign(Relative.CENTER)
                .apply(reward.getDisplay());
        CarvedRectangle icon = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(64, 64))
                .addChild(display);
        RewardDescription description = reward.getDescription();
        Tooltip.add(icon, () -> Tooltip.update(
                description.getDisplayName(),
                description.getEffectiveLore(),
                description.getDescription()
        ));
        return icon;
    }

}
