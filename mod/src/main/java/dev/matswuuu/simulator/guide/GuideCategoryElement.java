package dev.matswuuu.simulator.guide;

import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.V3;

public class GuideCategoryElement extends Button {

    public GuideCategoryElement() {
        setButtonColor(
                ButtonColor.GRAY_62
                        .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withActiveOutlineColor(Palette.BLUE)
                        .withHoverOutlineColor(Palette.BLUE_LIGHT)
                        .withNonActiveOutlineColor(Palette.BLUE)
        );
        setSize(new V3(422, 38));
    }

}
