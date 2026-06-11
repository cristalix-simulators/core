package dev.matswuuu.simulator.element;

import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.AnimationText;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.Relative;

import java.util.Arrays;

public class LoadingContainer extends Container {

    private final AnimationText loadingText;
    private boolean loadingEnabled = true;

    public LoadingContainer() {
        this.loadingText = new AnimationText();
        loadingText.setMessages(Arrays.asList(
                "\uF03A\n.",
                "\uF03A\n..",
                "\uF03A\n..."
        ), 400);
        loadingText.setScale(3)
                .setOriginAndAlign(Relative.CENTER);

        addChild(loadingText);
    }

    public void setLoadingEnabled(boolean loadingEnabled) {
        if (!loadingEnabled) {
            setLoading(false);
        }
        this.loadingEnabled = loadingEnabled;
    }

    public void setLoading(boolean loading) {
        if (!loadingEnabled) return;
        for (AbstractElement<?> child : getChildren()) {
            child.setEnabled(!loading);
        }
        loadingText.setEnabled(loading);
    }

}
