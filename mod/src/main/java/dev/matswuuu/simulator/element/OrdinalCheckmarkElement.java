package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.stat.range.StatRange;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.function.Consumer;

/**
 * Reusable stat priority row with a checkmark, a name label and an ordinal priority number.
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
 * Selected visuals are driven by checkmark/order colors and button outline only;
 * the button stays active so a selected row remains clickable to deselect.
 */
public class OrdinalCheckmarkElement extends Button {

    public static final double DEFAULT_WIDTH = 300;
    public static final double ROW_HEIGHT = 32;

    private static final String CHECKED = "";
    private static final String UNCHECKED = "";

    private final Text checkmarkText;
    private final Text nameText;
    private final Text orderText;

    @Getter
    private String statName;
    @Getter
    private String displayName;
    @Getter
    private String displayValue;
    private int order;

    private Consumer<OrdinalCheckmarkElement> onToggle;

    public OrdinalCheckmarkElement(String statName, String displayName) {
        this(statName, displayName, DEFAULT_WIDTH);
    }

    public OrdinalCheckmarkElement(String statName, String displayName, double width) {
        this.checkmarkText = new Text(UNCHECKED)
                .setOriginAndAlign(Relative.LEFT);
        this.nameText = new Text(displayName == null ? "" : displayName)
                .setPos(new V3(24, 0))
                .setClientAutoSkip(Math.max(0, width - 70))
                .setOriginAndAlign(Relative.LEFT);
        this.orderText = new Text("")
                .setPos(new V3(-8, 0))
                .setOriginAndAlign(Relative.RIGHT);

        setButtonColor(ButtonColor.GRAY_62);
        setSize(new V3(width, ROW_HEIGHT));
        addChild(checkmarkText, nameText, orderText);

        setStat(statName, displayName, null);
        updateVisuals();

        registerEvent(ButtonLeftActionEvent.class, event -> {
            if (onToggle != null) {
                onToggle.accept(this);
            }
        });
    }

    public OrdinalCheckmarkElement(StatRange<?> statRange) {
        this(statRange, DEFAULT_WIDTH);
    }

    public OrdinalCheckmarkElement(StatRange<?> statRange, double width) {
        this(
                statRange == null ? "" : statRange.getName(),
                statRange == null ? "" : statRange.getDisplayName(),
                width
        );
        if (statRange != null) {
            setStat(statRange);
        }
    }

    public OrdinalCheckmarkElement setStat(StatRange<?> statRange) {
        if (statRange == null) {
            return setStat("", "", null);
        }
        return setStat(statRange.getName(), statRange.getDisplayName(), statRange.getDisplayValue());
    }

    public OrdinalCheckmarkElement setStat(String statName, String displayName, String displayValue) {
        String normalizedStatName = statName == null ? "" : statName;
        if (!normalizedStatName.equals(this.statName)) {
            this.order = 0;
        }
        this.statName = normalizedStatName;
        this.displayName = displayName == null ? "" : displayName;
        this.displayValue = displayValue;
        nameText.setValue(this.displayName);
        if (displayValue == null || displayValue.isEmpty()) {
            setTooltip(this.displayName);
        } else {
            setTooltip(this.displayName + " " + displayValue);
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

    public OrdinalCheckmarkElement setWidth(double width) {
        setSize(new V3(width, ROW_HEIGHT));
        nameText.setClientAutoSkip(Math.max(0, width - 70));
        return this;
    }

    public boolean isSelected() {
        return order > 0;
    }

    public int getOrder() {
        return order;
    }

    private void updateVisuals() {
        boolean selected = isSelected();
        checkmarkText.setValue(selected ? CHECKED : UNCHECKED);
        checkmarkText.setColor(selected ? Palette.GREEN : Palette.WHITE);
        if (selected) {
            orderText.setValue(String.valueOf(order));
            orderText.setColor(Palette.GREEN);
        } else {
            orderText.setValue("");
            orderText.setColor(Palette.WHITE);
        }
        setOutlineColor(selected ? Palette.GREEN : null);
    }
}
