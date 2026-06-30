package dev.matswuuu.simulator.element.resource;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.NumberFormatter;

import java.util.function.Function;

public class ResourceElement extends HorizontalLayout {

    private final Text amountText;

    private GameResource resource;

    private Function<BigNumber, String> formatter;
    private boolean usePrefix;

    public ResourceElement(GameResource resource, boolean usePrefix) {
        this.resource = resource;
        this.usePrefix = usePrefix;

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(16, 16));

        this.amountText = new Text();

        setFormatter(BigNumber::getFormatted);

        setSpacing(4);
        addChild(display, amountText);
        Tooltip.add(this, () -> Tooltip.update(resource));
    }

    public ResourceElement(GameResource resource) {
        this(resource, true);
    }

    private void updateText() {
        BigNumber value = resource.getValue();
        String prefix = usePrefix && value.greaterThan(0) ? "+" : "";
        String formattedAmount = formatter.apply(value);
        amountText.setValue(prefix + formattedAmount);
    }

    public ResourceElement setFormatter(Function<BigNumber, String> formatter) {
        this.formatter = formatter;
        updateText();
        return this;
    }

}
