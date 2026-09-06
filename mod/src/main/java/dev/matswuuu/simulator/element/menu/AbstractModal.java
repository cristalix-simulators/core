package dev.matswuuu.simulator.element.menu;

import dev.matswuuu.simulator.element.header.Header;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class AbstractModal extends GuiModal {

    protected final Text loadingElement;

    protected VerticalLayout root;
    protected Header header;

    public AbstractModal() {
        this.loadingElement = new Text("\uF03A")
                .setScale(4)
                .setOriginAndAlign(Relative.CENTER);

        this.root = new VerticalLayout()
                .setSpacing(14)
                .setOriginAndAlign(Relative.CENTER);
        addChild(loadingElement, root);
        setCloseOnEsc(true);
        setLoading(false);
    }

    protected AbstractMenu getMenu() {
        return (AbstractMenu) getScreen();
    }

    protected void setHeader(String title) {
        root.removeChild(header);
        this.header = new Header(title, this);

        header.setSizeX(root.getSizeX() - root.getInset().getX() * 2);
        root.addChild(0, header);
    }

    public void setLoading(boolean loading) {
        loadingElement.setEnabled(loading);
        root.setEnabled(!loading);
    }

}
