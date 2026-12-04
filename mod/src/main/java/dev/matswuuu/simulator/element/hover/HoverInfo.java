package dev.matswuuu.simulator.element.hover;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

import java.util.function.Consumer;

/**
 * Plate shown under the crosshair while the player looks at a world object. It has a fixed set of
 * slots, top to bottom: caption, title, description, progress and action. A slot appears once it
 * is given a value and disappears when the value is null or empty, so one instance can describe
 * every state of its object.
 */
public class HoverInfo extends VerticalLayout {

    private static final double INSET = 14;
    private static final double SPACING = 10;
    private static final double TITLE_SCALE = 1.24;
    private static final V3 PROGRESS_SIZE = new V3(232, 22);

    private final Text caption = createText()
            .setColor(AbstractMenu.TEXT_HINT);
    private final Text title = createText()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(TITLE_SCALE);
    private final Text description = createText();
    private final ProgressBar progressBar = new ProgressBar()
            .setSize(PROGRESS_SIZE)
            .setCarveSize(2)
            .setInset(2)
            .setOriginAndAlign(Relative.CENTER)
            .setEnabled(false);
    private final Text action = createText();

    private Consumer<Boolean> shownListener = shown -> {
    };

    public HoverInfo() {
        progressBar.setColor(AbstractMenu.SURFACE_MUTED);
        progressBar.getBar().setColor(AbstractMenu.SUCCESS);
        progressBar.setText("");

        setInset(INSET);
        setSpacing(SPACING);
        setCarveSize(4);
        setColor(AbstractMenu.SURFACE_DIM);
        setPos(new V3(0, 16));
        setOriginAndAlign(Relative.TOP);
        setSkipRenderWhenPlayerListOpen(true);
        setSkipRenderWhenDebugInfoOpen(true);
        setInteractive(false);
        setEnabled(false);

        addChild(caption, title, description, progressBar, action);
    }

    public void register() {
        Overlay.add(this);
    }

    public void unregister() {
        setShown(false);
        Overlay.remove(this);
    }

    public void setShown(boolean shown) {
        setEnabled(shown);
        shownListener.accept(shown);
    }

    /**
     * Notified on every {@link #setShown}, for whatever has to give way to the plate.
     */
    public HoverInfo setShownListener(Consumer<Boolean> shownListener) {
        this.shownListener = shownListener;
        return this;
    }

    public HoverInfo setCaption(String value) {
        return setSlot(caption, value);
    }

    public HoverInfo setTitle(String value) {
        return setSlot(title, value);
    }

    public HoverInfo setDescription(String value) {
        return setSlot(description, value);
    }

    public HoverInfo setAction(String value) {
        return setSlot(action, value);
    }

    public HoverInfo setProgress(double progress) {
        progressBar.setProgressInstant(progress);
        progressBar.setEnabled(true);
        return this;
    }

    public HoverInfo setProgressText(String value) {
        progressBar.setText(value);
        return this;
    }

    public HoverInfo setProgressColor(Color color) {
        progressBar.getBar().setColor(color);
        return this;
    }

    public HoverInfo hideProgress() {
        progressBar.setEnabled(false);
        return this;
    }

    private HoverInfo setSlot(Text slot, String value) {
        boolean present = value != null && !value.isEmpty();
        if (present) {
            slot.setValue(value);
        }
        slot.setEnabled(present);
        return this;
    }

    private static Text createText() {
        return new Text()
                .setOriginAndAlign(Relative.CENTER)
                .setEnabled(false);
    }

}
