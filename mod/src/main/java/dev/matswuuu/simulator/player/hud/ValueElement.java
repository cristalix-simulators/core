package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ValueElement extends CarvedRectangle {

    private final Text text;
    private final String valueEmoji;
    private final boolean resize;

    private ValueElement(String id,
                         String valueEmoji,
                         boolean resize) {
        this.valueEmoji = valueEmoji;
        this.resize = resize;

        this.text = new Text()
                .setOriginAndAlign(Relative.CENTER);

        setId(id);
        setCarveSize(2);
        setColor(Palette.BLACK_62);
        addChild(text);

        updateValue("0");
    }

    public ValueElement(String id,
                        String valueEmoji,
                        String tooltip,
                        boolean resize) {
        this(id, valueEmoji, resize);
        setTooltip(tooltip, true);
    }

    public ValueElement(String id,
                        String valueEmoji,
                        GameObject gameObject,
                        boolean resize) {
        this(id, valueEmoji, resize);
        Tooltip.add(this, () -> Tooltip.update(gameObject));
    }

    public ValueElement(String id,
                        String valueEmoji,
                        String tooltip) {
        this(id, valueEmoji, tooltip, false);
    }


    public ValueElement(String id,
                        String valueEmoji,
                        GameObject gameObject) {
        this(id, valueEmoji, gameObject, false);
    }

    public void updateValue(String value) {
        text.setValue(valueEmoji + " " + value);
        if (resize) {
            setSize(new V3(text.getSizeX() + 8 * 2, 32));
        }
    }

}