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
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

public class QuestInfoModal extends AbstractModal {

    private static final double WIDTH = 350;

    private final Text text;
    private final HorizontalLayout rewardLayout;

    public QuestInfoModal() {
        this.text = new Text()
                .setClientAutoSkip(WIDTH / 2);

        this.rewardLayout = new HorizontalLayout()
                .setSpacing(10);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(
                        AbstractMenu.getBlock("Требования", WIDTH, text),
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
        StringBuilder builder = new StringBuilder();
        for (RequirementData requirement : requirements) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            RequirementDescription description = requirement.getDescription();
            builder.append(description.getDisplayName())
                    .append(" ")
                    .append(requirement.getProgressText());
        }
        text.setValue(builder.toString());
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
