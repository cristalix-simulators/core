package dev.matswuuu.simulator.element.header;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

import java.util.List;

@Getter
public class Footer extends CarvedRectangle {

    private final HorizontalLayout textLayout;

    public Footer() {
        this.textLayout = new HorizontalLayout()
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT);

        setSize(new V3(0, 38));
        setColor(AbstractMenu.BACKGROUND_COLOR);
        addChild(textLayout);
    }

    public void setText(List<String> text) {
        textLayout.clearChildren();

        double x = 0;
        for (String s : text) {
            x += TextUtil.getLocalizedTextWidth(s);
            textLayout.addChild(new Text(s));
        }
        textLayout.setSpacing((getSizeX() - 28 - x) / (text.size() - 1));

        setAlpha(text.isEmpty() ? 0 : 1);
    }

}
