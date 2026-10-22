package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

import java.util.function.Consumer;

/**
 * Reusable ordinal priority row with a checkmark, a label and an ordinal priority number.
 * <p>
 * Stateless regarding ordering: the owning modal/list manager assigns priority numbers
 * via {@link #setOrder(int)} when the selection order changes. This element never
 * performs server calls; it only notifies {@code onToggle} on click.
 * <p>
 * Single source of truth for selection is {@code order}: selected means {@code order > 0}.
 * {@link #setSelected(boolean)} is a convenience that clears the order ({@code false})
 * or assigns a placeholder order of {@code 1} when currently unselected ({@code true});
 * owners should call {@link #setOrder(int)} with the real priority afterwards.
 * <p>
 * Selected visuals are driven by checkmark/order colors and background outline only;
 * the row stays clickable when selected so it can be deselected.
 */
public class OrdinalCheckmarkElement extends CarvedRectangle {

    public static final double DEFAULT_WIDTH = 300;
    public static final double ROW_HEIGHT = 32;

    private static final String CHECKED = "";
    private static final String UNCHECKED = "";

    private final Text checkmarkText;
    private final Text nameText;
    private final Text orderText;

    @Getter
    private String key;
    @Getter
    private String label;
    @Getter
    private String detail;
    private int order;

    private Consumer<OrdinalCheckmarkElement> onToggle;

    public OrdinalCheckmarkElement(String key, String label) {
        this(key, label, DEFAULT_WIDTH);
    }

    public OrdinalCheckmarkElement(String key, String label, double width) {
        this.checkmarkText = new Text(UNCHECKED)
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT);
        this.nameText = new Text(label == null ? "" : label)
                .setPos(new V3(checkmarkText.getPosX() + checkmarkText.getScaledSizeX() + 10, 0))
                .setClientAutoSkip(Math.max(0, width - 70))
                .setOriginAndAlign(Relative.LEFT);
        this.orderText = new Text("")
                .setPos(new V3(-8, 0))
                .setOriginAndAlign(Relative.RIGHT);

        setColor(AbstractMenu.BACKGROUND_COLOR);
        setSize(new V3(width, ROW_HEIGHT));
        addChild(checkmarkText, nameText, orderText);

        setItem(key, label, null);
        updateVisuals();

        registerEvent(MouseLeftClickEvent.class, event -> {
            if (onToggle != null) {
                onToggle.accept(this);
            }
        });
    }

    public OrdinalCheckmarkElement setItem(String key, String label, String detail) {
        if (!key.equals(this.key)) {
            this.order = 0;
        }

        this.key = key;
        this.label = label;
        this.detail = detail;

        nameText.setValue(this.label);

        if (detail == null || detail.isEmpty()) {
            setTooltip(this.label);
        } else {
            setTooltip(TextUtil.getLocalizedText(this.label) + " " + TextUtil.getLocalizedText(detail));
        }
        updateVisuals();
        return this;
    }

    public OrdinalCheckmarkElement setSelected(boolean selected) {
        if (selected) {
            if (this.order == 0) {
                this.order = 1;
            }
        } else {
            this.order = 0;
        }
        updateVisuals();
        return this;
    }

    public OrdinalCheckmarkElement setOrder(int order) {
        this.order = Math.max(0, order);
        updateVisuals();
        return this;
    }

    public OrdinalCheckmarkElement setOnToggle(Consumer<OrdinalCheckmarkElement> onToggle) {
        this.onToggle = onToggle;
        return this;
    }

    @Override
    public OrdinalCheckmarkElement setSize(V3 size) {
        super.setSize(size);
        nameText.setClientAutoSkip(Math.max(0, size.getX() - 70));
        return this;
    }

    public boolean isSelected() {
        return order > 0;
    }

    private void updateVisuals() {
        boolean selected = isSelected();
        checkmarkText.setValue(selected ? CHECKED : UNCHECKED);
        checkmarkText.setColor(selected ? AbstractMenu.SUCCESS : AbstractMenu.TEXT_PRIMARY);
        if (selected) {
            orderText.setValue(String.valueOf(order));
            orderText.setColor(AbstractMenu.SUCCESS);
        } else {
            orderText.setValue("");
            orderText.setColor(AbstractMenu.TEXT_PRIMARY);
        }
    }
}
