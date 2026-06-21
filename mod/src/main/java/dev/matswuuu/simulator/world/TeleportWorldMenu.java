package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.visual.TextureDisplay;
import dev.xdark.clientapi.render.font.Font;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.awt.*;
import java.util.List;

public class TeleportWorldMenu extends AbstractMenu {

    private VerticalScrollView<GridLayout> worldScroll;
    private WorldElement firstWorldElement;

    private Text selectedTitleText;
    private Text selectedDescriptionText;
    private WorldInfoElement worldInfoElement;

    public TeleportWorldMenu(WorldInfoElement worldInfoElement) {
        this.worldInfoElement = worldInfoElement;

        VerticalLayout rightBlock = rightBlock();
        VerticalLayout leftBlock = leftBlock(rightBlock.getSizeY());

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);
        getRootElement()
                .addChild(layout);
        setHeader("Выбор локации");
    }

    private VerticalLayout leftBlock(double y) {
        VerticalLayout topPreview = topPreview(y);

        Button teleportButton = new Button()
                .setSize(new V3(508, 38));

        return new VerticalLayout()
                .setSpacing(14)
                .addChild(topPreview, worldInfoElement, teleportButton);
    }

    private VerticalLayout topPreview(double y) {
        Image previewImage = new Image()
                .setCarveSize(4)
                .setCarveCorners(true, true, false, false)
                .setSize(new V3(508, 180))
                .setOutline(2)
                .setOutlineColor(Palette.WHITE_28);

        this.selectedTitleText = new Text();
        Rectangle line = new Rectangle()
                .setColor(Palette.GRAY_28)
                .setSize(new V3(480, 2));
        this.selectedDescriptionText = new Text()
                .setAutoSkip(480)
                .setColor(MinecraftColor.MINECRAFT_7);
        VerticalLayout content = new VerticalLayout()
                .setInset(14)
                .setSpacing(8)
                .setCarveCorners(false, false, true, true)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(selectedTitleText, line, selectedDescriptionText);

        VerticalLayout layout = new VerticalLayout()
                .addChild(previewImage, content);
        layout.registerEvent(LayoutRescaleEvent.class, event -> {
            double infoY = y - layout.getSizeY() - 14 - 14 - 38;
            worldInfoElement.setSizeY(infoY);
        });
        return layout;
    }

    private VerticalLayout rightBlock() {
        this.firstWorldElement = new WorldElement(this, new V3(694, 160), true);
        firstWorldElement.getTitleText().setColor(Palette.BLUE_LIGHT);

        this.worldScroll = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(694 - 14, 408));
        worldScroll.getLayout()
                .setColumns(2)
                .setSpacing(14);
        worldScroll.getHandle()
                .setColor(Palette.GREY_62);
        worldScroll.getBar()
                .setColor(Palette.GREY_DARK_62);

        return new VerticalLayout()
                .setInset(14)
                .setSpacing(10)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(firstWorldElement, new Wrapper(worldScroll));
    }

    public void select(WorldData world) {
        selectedTitleText.setValue(world.getId());
        selectedDescriptionText.setValue(world.getDescription());
    }

    public void setWorlds(List<WorldData> worlds) {
        WorldData firstWorld = worlds.get(0);
        firstWorldElement.setWorld(firstWorld);
        firstWorldElement.setTitle(firstWorld.getDisplayName());
        firstWorldElement.setDescription(firstWorld.getDescription());
        firstWorldElement.setTexture(firstWorld.getPreviewTexture());

        worldScroll.clearChildren();
        for (int i = 1; i < worlds.size(); i++) {
            WorldData world = worlds.get(i);
            String fullName = String.format("§6#%s§r %s", i, world.getDisplayName());
            WorldElement element = new WorldElement(this, new V3(334, 140), false);
            element.setWorld(world);
            element.setTitle(fullName);
            element.setTexture(firstWorld.getPreviewTexture());
            worldScroll.addChild(element);
        }
    }

}
