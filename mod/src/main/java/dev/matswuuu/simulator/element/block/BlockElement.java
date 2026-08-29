package dev.matswuuu.simulator.element.block;

import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

@Getter
public class BlockElement<T extends AbstractElement<?>> extends VerticalLayout {

    protected final TitleElement titleElement;
    protected final T content;

    public BlockElement(T content) {
        this.titleElement = new TitleElement();
        this.content = content;

        setSpacing(8);
        addChild(titleElement, content);
    }

    public BlockElement<T> setMaxWidth(double maxWidth) {
        titleElement.setMaxWidth(maxWidth);
        return this;
    }

}
