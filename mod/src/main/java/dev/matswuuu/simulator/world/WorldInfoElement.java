package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.V3;

public class WorldInfoElement extends CarvedRectangle {

    public WorldInfoElement() {
        setColor(AbstractMenu.BACKGROUND_COLOR);
        setSize(new V3(508, 0));
    }

}
