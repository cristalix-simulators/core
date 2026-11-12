package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rank.RankMenuPayload.ConditionData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * One condition of the list on the left: its name, the rank the player reached on it and
 * how far the player got towards the next one.
 */
public class RankConditionElement extends Button {

    private static final double PADDING = 10;

    public RankConditionElement(ConditionData condition, V3 size) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(48, 48))
                .setPos(new V3(PADDING, 0))
                .setOriginAndAlign(Relative.LEFT)
                .apply(condition.getDisplay());

        double width = size.getX() - PADDING * 2 - display.getPosX() - display.getSizeX() - 8;

        Text nameText = new Text(condition.getDisplayName())
                .setFont(Font.MINECRAFT_FIVE)
                .setOriginAndAlign(Relative.LEFT);
        Text rankText = new Text(SimulatorI18n.of(SimulatorI18n.RANK_CURRENT_RANK, condition.getRank()))
                .setColor(MinecraftColor.MINECRAFT_7)
                .setOriginAndAlign(Relative.RIGHT);
        Container textContainer = new Container()
                .setSize(new V3(width, 16))
                .setPos(new V3(PADDING + display.getPosX() + display.getSizeX() + 8, PADDING))
                .addChild(nameText, rankText);

        ProgressBar progressBar = new ProgressBar(condition.getProgress())
                .setCarveSize(2)
                .setSize(new V3(width, 12))
                .setPos(new V3(PADDING + display.getPosX() + display.getSizeX() + 8, -PADDING))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        progressBar.getBar().setColor(AbstractMenu.SUCCESS);

        setButtonColor(AbstractMenu.SELECTABLE_BUTTON);
        setSize(size);
        addChild(display, textContainer, progressBar);
    }
}
