package dev.matswuuu.simulator.element;

import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.layout.AbstractLayout;
import gg.cristalix.enginex.element.scrollview.type.HorizontalScrollView;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.V3;

public class Wrapper extends Container {

    public Wrapper(VerticalScrollView<?> verticalScrollView) {
        double v = verticalScrollView.getBar().getPosX() + verticalScrollView.getBar().getSizeX();
        setSize(verticalScrollView.getSize().add(new V3(v, 0)));
        addChild(verticalScrollView);
    }

    public Wrapper(HorizontalScrollView<?> horizontalScrollView) {
        double v = horizontalScrollView.getBar().getPosY() + horizontalScrollView.getBar().getSizeY();
        setSize(horizontalScrollView.getSize().add(new V3(0, v)));
        addChild(horizontalScrollView);
    }

    public Wrapper(LazyVerticalScrollView<?> verticalScrollView) {
        double v = verticalScrollView.getBar().getPosX() + verticalScrollView.getBar().getSizeX();
        setSize(verticalScrollView.getSize().add(new V3(v, 0)));
        addChild(verticalScrollView);
    }

    public Wrapper(AbstractLayout<?> layout) {
        setSize(layout.getSize());
        addChild(layout);
        layout.registerEvent(LayoutRescaleEvent.class, event -> setSize(layout.getSize()));
    }

}
