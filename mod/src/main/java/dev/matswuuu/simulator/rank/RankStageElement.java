package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rank.RankMenuPayload.RankData;
import dev.matswuuu.simulator.rank.RankMenuPayload.RankState;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.stat.Stat;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class RankStageElement extends Container {

    public static final double BADGE_SIZE = 32;
    public static final double BADGE_INSET = 8;
    private static final double CONNECTOR_WIDTH = 2;
    public static final double ROW_SPACING = 10;

    /**
     * @param rank  the rank to show
     * @param totalWidth totalWidth of the row
     * @param last  whether this is the last rank, in which case no line joins it to a next one
     */
    public RankStageElement(RankMenuPayload.ConditionData conditionData,
                            RankData rank,
                            double totalWidth,
                            boolean last) {
        boolean next = rank.getState() == RankState.NEXT;

        CompoundDisplay badgeDisplay = new CompoundDisplay()
                .setSize(new V3(BADGE_SIZE, BADGE_SIZE))
                .setOriginAndAlign(Relative.CENTER)
                .apply(rank.getDisplay());
        CarvedRectangle badge = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(BADGE_SIZE, BADGE_SIZE).add(BADGE_INSET * 2))
                .setTooltip(conditionData.getRankName())
                .addChild(badgeDisplay);

        int inset = next ? 14 : 0;
        double width = totalWidth - badge.getSizeX() - 10 - inset * 2;

        RequirementData requirement = rank.getRequirement();
        Text descriptionText = new Text(requirement.getDescription().getDisplayName())
                .setClientAutoSkip(100)
                .setOriginAndAlign(Relative.LEFT);
        Text bonusText = new Text(rank.getBonusStat().getWithName())
                .setOriginAndAlign(Relative.RIGHT);
        Container textContainer = new Container()
                .setSize(new V3(width, 16))
                .addChild(descriptionText, bonusText);

        ProgressBar progressBar = new ProgressBar(requirement.getProgress())
                .setCarveSize(2)
                .setSize(new V3(width, 12))
                .setEnabled(next);
        progressBar.getBar().setColor(AbstractMenu.SUCCESS);

        Text progressText = new Text(requirement.getProgressText())
                .setEnabled(next);

        VerticalLayout layout = new VerticalLayout()
                .setInset(next ? inset : 0)
                .setSpacing(10)
                .setPos(new V3(badge.getSizeX() + 14, 0))
                .setColor(next ? AbstractMenu.BACKGROUND_COLOR : Palette.WHITE_0)
                .setOriginAndAlign(next ? Relative.TOP_LEFT : Relative.LEFT)
                .addChild(textContainer, progressBar, progressText);
        Container wrapper = new Container()
                .setSize(new V3(layout.getSizeX(), Math.max(badge.getSizeY(), layout.getSizeY())))
                .addChild(layout);

        Rectangle connector = new Rectangle()
                .setColor(AbstractMenu.outlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(new V3(
                        CONNECTOR_WIDTH,
                        Math.max(0, layout.getSizeY() - badge.getSizeY()) + (last ? 0 : ROW_SPACING)
                ))
                .setPos(new V3(badge.getSizeX() / 2, badge.getSizeY()));
        connector.setEnabled(!last);

        setSize(new V3(
                totalWidth,
                Math.max(badge.getSizeY(), layout.getSizeY()) + (last ? 0 : ROW_SPACING)
        ));
        addChild(badge, connector, wrapper);
    }

}
