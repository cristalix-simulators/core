package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.carved.ProgressBar;
import lombok.Getter;
import lombok.Setter;

public class ProgressValueElement<T> extends ProgressBar implements ValueElement<T> {

    private final String valueEmoji;
    @Setter
    @Getter
    private T value;

    private ProgressValueElement(String id,
                                 String valueEmoji) {
        this.valueEmoji = valueEmoji;

        setId(id);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        getBar().setColor(AbstractMenu.SUCCESS);

        updateValue("0");
    }

    public ProgressValueElement(String id,
                                String valueEmoji,
                                String tooltip) {
        this(id, valueEmoji);
        setTooltip(tooltip, true);
    }

    public ProgressValueElement(String id,
                                String valueEmoji,
                                GameObject gameObject) {
        this(id, valueEmoji);
        Tooltip.add(this, () -> Tooltip.update(gameObject));
    }

    public String formatValue(String value) {
        return ValueElement.format(valueEmoji, value);
    }

    @Override
    public void updateValue(String value) {
        setText(formatValue(value));
    }

    @Override
    public AbstractElement<?> asElement() {
        return this;
    }

}
