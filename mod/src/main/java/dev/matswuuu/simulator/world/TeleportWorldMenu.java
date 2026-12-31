package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.world.payload.OpenTeleportWorldMenuPayload.WorldData;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

public class TeleportWorldMenu extends AbstractMenu {

    private VerticalScrollView<GridLayout> worldScroll;
    private WorldElement firstWorldElement;
    private WorldData selectedWorld;

    private Image previewImage;
    private Text selectedTitleText;
    private Text selectedDescriptionText;
    private Button teleportButton;
    private WorldInfoElement worldInfoElement;

    private int worldColumns = 2;

    private Wrapper worldScrollWrapper;

    public TeleportWorldMenu(WorldInfoElement worldInfoElement) {
        this.worldInfoElement = worldInfoElement;

        VerticalLayout rightBlock = rightBlock();
        VerticalLayout leftBlock = leftBlock(rightBlock.getSizeY());

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);

        UIHintElement worldsHint = new UIHintElement("worlds")
                .setText(SimulatorI18n.of(SimulatorI18n.WORLD_TUTORIAL_WORLDS))
                .setTextOriginAndAlign(Relative.TOP, Relative.BOTTOM)
                .follow(worldScrollWrapper);
        UIHintElement firstWorldHint = new UIHintElement("first-world")
                .setText(SimulatorI18n.of(SimulatorI18n.WORLD_TUTORIAL_FIRST_WORLD))
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(firstWorldElement);
        UIHintElement infoHint = new UIHintElement("info")
                .setText(SimulatorI18n.of(SimulatorI18n.WORLD_TUTORIAL_INFO))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT)
                .follow(worldInfoElement);
        UIHintElement teleportHint = new UIHintElement("teleport")
                .setText(SimulatorI18n.of(SimulatorI18n.WORLD_TUTORIAL_TELEPORT))
                .setTextOriginAndAlign(Relative.TOP, Relative.BOTTOM)
                .follow(teleportButton);

        Wrapper content = new Wrapper(layout);
        content.addChild(worldsHint, firstWorldHint, infoHint, teleportHint);
        getRootElement()
                .addChild(content);
        setHeader(SimulatorI18n.of(SimulatorI18n.WORLD_TELEPORT_TITLE));
        setCloseKeys(SimulatorMod.OPEN_WORLD_TELEPORT);

        TutorialSequence tutorialSequence = new TutorialSequence("world-teleport-menu");
        tutorialSequence.addHint(worldsHint, firstWorldHint, infoHint, teleportHint);
        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);
    }

    private VerticalLayout leftBlock(double y) {
        VerticalLayout topPreview = topPreview(y);

        this.teleportButton = new Button(SimulatorI18n.of(SimulatorI18n.WORLD_TELEPORT_BUTTON))
                .setSize(new V3(508, 38));
        teleportButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            WorldData world = selectedWorld;
            Enginex.getChat().sendChatMessage("/world " + world.getId());
            close();
        });

        return new VerticalLayout()
                .setSpacing(14)
                .addChild(topPreview, worldInfoElement, teleportButton);
    }

    private VerticalLayout topPreview(double y) {
        this.previewImage = new Image()
                .setCarveSize(4)
                .setCarveCorners(true, true, false, false)
                .setOutline(2)
                .setOutlineColor(AbstractMenu.OUTLINE_SUBTLE)
                .setSize(new V3(508, 180));

        this.selectedTitleText = new Text()
                .setFont(Font.MINECRAFT_FIVE);
        Rectangle line = new Rectangle()
                .setColor(AbstractMenu.SURFACE_DIVIDER)
                .setSize(new V3(480, 2));
        this.selectedDescriptionText = new Text()
                .setAutoSkip(480)
                .setColor(AbstractMenu.TEXT_HINT);
        VerticalLayout content = new VerticalLayout()
                .setInset(14)
                .setSpacing(8)
                .setCarveCorners(false, false, true, true)
                .setCarveOutlines(false, true, true, true)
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
        firstWorldElement.getTitleText().setColor(AbstractMenu.ACCENT_HOVER);

        this.worldScroll = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(694 - 14, 408));
        worldScroll.getLayout()
                .setColumns(2)
                .setSpacing(14);
        worldScroll.getHandle()
                .setColor(AbstractMenu.SCROLL_HANDLE);
        worldScroll.getBar()
                .setColor(AbstractMenu.SCROLL_BAR);

        this.worldScrollWrapper = new Wrapper(worldScroll);

        return new VerticalLayout()
                .setInset(14)
                .setSpacing(10)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(firstWorldElement, worldScrollWrapper);
    }

    public void select(WorldElement worldElement) {
        this.selectedWorld = worldElement.getWorld();
        selectedTitleText.setValue(selectedWorld.getDisplayName());
        selectedDescriptionText.setValue(selectedWorld.getDescription());
        worldInfoElement.loadEntities(selectedWorld);

        if (selectedWorld.isAvailable()) {
            teleportButton.setActiveInstant(true);
            teleportButton.setText(SimulatorI18n.of(SimulatorI18n.WORLD_TELEPORT_BUTTON));
            teleportButton.setButtonColorInstant(AbstractMenu.PRIMARY_BUTTON);
        } else {
            teleportButton.setActiveInstant(false);
            teleportButton.setText(SimulatorI18n.of(SimulatorI18n.COMMON_UNAVAILABLE));
            teleportButton.setButtonColorInstant(AbstractMenu.DANGER_BUTTON);
        }

        SimulatorTexture.setTexture(previewImage, selectedWorld.getPreviewTexture().getPath());
        firstWorldElement.setSelected(false);
        worldScroll.getChildren(WorldElement.class).forEach(element -> element.setSelected(false));
        worldElement.setSelected(true);
    }

    public void setWorldColumns(int columns) {
        if (columns != 1 && columns != 2) {
            throw new IllegalArgumentException("World columns must be 1 or 2");
        }

        this.worldColumns = columns;
        worldScroll.getLayout().setColumns(columns);
        worldScroll.setDisableBarOnInactive(columns == 1);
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
            String fullName = SimulatorI18n.of(SimulatorI18n.COMMON_WORLD_NUMBER_NAME, i, world.getDisplayName());

            double cardWidth = worldColumns == 1 ? 680 : 334;
            double cardHeight = worldColumns == 1 ? 196 : 140;
            WorldElement element = new WorldElement(this, new V3(cardWidth, cardHeight), false);

            element.setWorld(world);
            element.setTitle(fullName);
            element.setTexture(world.getPreviewTexture());
            worldScroll.addChild(element);
        }

        select(firstWorldElement);
    }

}
