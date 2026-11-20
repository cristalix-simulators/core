package dev.matswuuu.simulator.element.block;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

public class TitleElement extends Mask {

    @Getter
    private final Text text;
    private final Rectangle line1;
    private final Rectangle line2;

    @Getter
    private double maxWidth;

    public TitleElement() {
        this.text = new Text()
                .setFont(Font.MINECRAFT_FIVE);
        Rectangle line = new Rectangle()
                .setColor(AbstractMenu.SURFACE_DIVIDER);
        this.line1 = line.clone();
        this.line2 = line.clone();

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(line1, text, line2);

        addChild(layout);
    }

    public TitleElement setTitle(String title) {
        text.setValue(title == null ? "" : TextUtil.getLocalizedText(title).toUpperCase());
        return this;
    }

    public TitleElement setMaxWidth(double maxWidth) {
        this.maxWidth = maxWidth;
        V3 lineSize = new V3(maxWidth / 2, 2);
        line1.setSize(lineSize);
        line2.setSize(lineSize);
        setSize(new V3(maxWidth, 16));
        return this;
    }

}
