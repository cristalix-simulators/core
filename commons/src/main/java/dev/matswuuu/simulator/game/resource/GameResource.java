package dev.matswuuu.simulator.game.resource;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("textureDisplay")
    private TextureDisplay textureDisplay;
    @SerializedName("textDisplay")
    private TextDisplay textDisplay;
    @SerializedName("shortFormat")
    private boolean shortFormat;
    @SerializedName("value")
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
