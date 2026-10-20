package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.world.payload.OpenTeleportWorldMenuPayload.WorldData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;
import lombok.Setter;

@Getter
public class WorldElement extends Image {

    private final Text titleText;
    private final Text descriptionText;
    private final Text teleportText;
    private final CarvedRectangle tintCarved;
    @Setter
    private WorldData world;
    private boolean selected;

    public WorldElement(TeleportWorldMenu worldMenu,
                        V3 size,
                        boolean enableDescription) {
        this.titleText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setPos(new V3(14, 14));
        this.descriptionText = new Text()
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .setEnabled(enableDescription);
        CarvedRectangle descriptionCarved = new CarvedRectangle()
                .setCarveCorners(false, false, true, true)
                .setColor(AbstractMenu.SURFACE_DIM)
                .setSize(new V3(size.getX(), enableDescription ? 68 : 44))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .addChild(titleText, descriptionText);

        this.teleportText = new Text()
                .setScale(2)
                .setOriginAndAlign(Relative.CENTER);
        this.tintCarved = new CarvedRectangle()
                .setColor(AbstractMenu.SURFACE_DIM)
                .setSize(size)
                .addChild(teleportText)
                .setAlpha(0);

        setCarveSize(4);
        setSize(size);
        setOutline(2);
        setOutlineColor(AbstractMenu.OUTLINE_SUBTLE);
        addChild(descriptionCarved, tintCarved);
        registerEvent(HoverEvent.class, event -> {
            if (selected) return;
            SimpleAnimation.playAlpha(
                    tintCarved,
                    event.isHover() ? 1 : 0,
                    Animation.DEFAULT_ANIMATION_SPEED,
                    Animation.DEFAULT_OUT_ANIMATION
            );
        });
        registerEvent(MouseLeftClickEvent.class, event -> worldMenu.select(this));
    }

    public void setTitle(String title) {
        titleText.setValue(title);
    }

    public void setDescription(String description) {
        String truncated = TextUtil.truncateMessage(description, (int) ((getSizeX() - 28) / 2), false);
        descriptionText.setValue(truncated);
    }

    public void setTexture(TextureDisplay textureDisplay) {
        SimulatorTexture.setTexture(this, textureDisplay.getPath());
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        Animation.stop(this, "change_color");
        tintCarved.setOutlineColor(selected ? AbstractMenu.ACCENT : AbstractMenu.OUTLINE_SUBTLE);
        tintCarved.setAlpha(selected ? 1 : 0);
        teleportText.setValue(selected
                ? SimulatorI18n.of(SimulatorI18n.WORLD_SELECTED)
                : SimulatorI18n.of(SimulatorI18n.WORLD_SELECT));
    }

}
