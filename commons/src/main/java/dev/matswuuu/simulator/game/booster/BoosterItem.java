package dev.matswuuu.simulator.game.booster;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Data
public abstract class BoosterItem implements GameObject, CountableItem {

    public static final String TYPE = "booster";

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("textureDisplay")
    private TextureDisplay textureDisplay;
    @SerializedName("itemDisplay")
    private ItemDisplay itemDisplay;
    @SerializedName("quantity")
    private BigNumber quantity;
    @SerializedName("boosterType")
    private String boosterType;
    @SerializedName("duration")
    private Duration duration;
    @SerializedName("emoji")
    private String emoji;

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
    public List<String> getExtraDescription() {
        List<String> descriptions = new ArrayList<>();
        descriptions.add(SimulatorI18n.of(SimulatorI18n.BOOSTER_DURATION, TimeUtils.formatDuration(duration)));
        return descriptions;
    }

    @Override
    public Display getDisplay() {
        return textureDisplay;
    }

    @Override
    public BigNumber getQuantity() {
        return quantity;
    }

    @Override
    public void setQuantity(BigNumber quantity) {
        this.quantity = quantity;
    }

}
