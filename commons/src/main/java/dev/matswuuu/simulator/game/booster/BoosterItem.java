package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

import java.time.Duration;

@Data
public abstract class BoosterItem implements GameObject, CountableItem {

    public static final String TYPE = "booster";

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay textureDisplay;
    private ItemDisplay itemDisplay;
    private BigNumber quantity;
    private String boosterType;
    private Duration duration;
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
