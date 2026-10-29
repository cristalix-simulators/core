package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

public class StaticValueElement<T> extends CarvedRectangle implements ValueElement<T> {

    @Getter
    private final Text text;
    private final String valueEmoji;
    private final boolean resize;
    @Setter
    @Getter
    private T value;

    private StaticValueElement(String id,
                               String valueEmoji,
                               boolean resize) {
        this.valueEmoji = valueEmoji;
        this.resize = resize;

        this.text = new Text()
                .setOriginAndAlign(Relative.CENTER);

        setId(id);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        addChild(text);

        updateValue("0");
    }

    public StaticValueElement(String id,
                              String valueEmoji,
                              String tooltip,
                              boolean resize) {
        this(id, valueEmoji, resize);
        setTooltip(tooltip, true);
    }

    public StaticValueElement(String id,
                              String valueEmoji,
                              GameObject gameObject,
                              boolean resize) {
        this(id, valueEmoji, resize);
        Tooltip.add(this, () -> Tooltip.update(gameObject));
    }

    public StaticValueElement(String id,
                              String valueEmoji,
                              String tooltip) {
        this(id, valueEmoji, tooltip, false);
    }

    public StaticValueElement(String id,
                              String valueEmoji,
                              GameObject gameObject) {
        this(id, valueEmoji, gameObject, false);
    }

    public String formatValue(String value) {
        return ValueElement.format(valueEmoji, value);
    }

    @Override
    public void updateValue(String value) {
        text.setValue(formatValue(value));
        if (resize) {
            setSize(new V3(text.getSizeX() + 8 * 2, 32));
        }
    }

    @Override
    public AbstractElement<?> asElement() {
        return this;
    }

}
