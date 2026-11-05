package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class GameResource implements GameObject, CountableItem {

    public static final String TYPE = "resource";
    public static final TypeRegistry<GameResource> REGISTRY = new TypeRegistry<>(GameResource.class, map -> {
        map.put(TYPE, GameResource.class);
    });

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay textureDisplay;
    private TextDisplay textDisplay;
    private boolean shortFormat;
    private BigNumber value;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public Display getDisplay() {
        return textureDisplay;
    }

    @Override
    public BigNumber getQuantity() {
        return value;
    }

    @Override
    public void setQuantity(BigNumber quantity) {
        this.value = quantity;
    }

    public String getFormattedValue() {
        return formatValue(value);
    }

    public String formatValue(BigNumber value) {
        return shortFormat ? value.getFormatted() : NumberUtils.formatWithDot(value.toDouble());
    }

}
