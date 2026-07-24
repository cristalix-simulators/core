package dev.matswuuu.simulator.player;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.error.ErrorModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.xdark.clientapi.entity.EntityPlayer;
import dev.xdark.clientapi.entity.FakeEntityPlayer;
import dev.xdark.clientapi.network.NetworkPlayerInfo;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.player.PlayerModel;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.EntityUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

public class InventoryMenu extends AbstractMenu {

    private static FakeEntityPlayer ENTITY;

    private final VerticalLayout pageIconLayout;
    private final VerticalLayout pageLayout;
    private Text nameText;
    private PlayerModel playerModel;

    @Getter
    private UUID playerId;

    @Setter
    @Getter
    private InventoryPage activePage;

    public InventoryMenu() {
        this.pageIconLayout = categoryLayout();
        this.pageLayout = pageLayout();

        CarvedRectangle leftBlock = leftBlock();
        CarvedRectangle rightBlock = rightBlock();

        HorizontalLayout horizontalLayout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock, pageIconLayout);
        getRootElement()
                .addChild(horizontalLayout);
        setCloseKeys(SimulatorMod.OPEN_INVENTORY);
    }

    private CarvedRectangle leftBlock() {
        this.nameText = new Text("\uF03A")
                .setPos(new V3(14, 14));
        CarvedRectangle nickCarved = new CarvedRectangle()
                .setSize(new V3(436 - 28, 16 + 14 * 2))
                .setColor(BACKGROUND_COLOR)
                .setPos(new V3(0, 14))
                .setOriginAndAlign(Relative.TOP)
                .addChild(nameText);

        this.playerModel = new PlayerModel()
                .setOriginAndAlign(Relative.BOTTOM)
                .setScaleModel(164)
                .setCursorFocused(true)
                .p13nRender(true)
                .setPosition(new V3(0, -28));

        return new CarvedRectangle()
                .setColor(BACKGROUND_COLOR)
                .setSize(new V3(436, 552))
                .addChild(nickCarved, playerModel);
    }

    private CarvedRectangle rightBlock() {
        return new CarvedRectangle()
                .setColor(BACKGROUND_COLOR)
                .setSize(new V3(716, 552))
                .addChild(pageLayout);
    }

    private VerticalLayout categoryLayout() {
        return new VerticalLayout()
                .setSpacing(14);
    }

    private VerticalLayout pageLayout() {
        return new VerticalLayout()
                .setPos(new V3(14, 14));
    }

    public void addPage(InventoryPage page) {
        pageLayout.addChild(page);
        pageIconLayout.addChild(page.getIconElement());
        setHeader("Инвентарь"); // Resize
    }

    public void setPlayer(UUID playerId,
                          String playerName,
                          GameProfile gameProfile) {
        this.playerId = playerId;
        nameText.setValue(playerName);

        if (ENTITY == null) {
            ENTITY = EntityUtil.createFakePlayer();
            playerModel.setEntityPlayer(ENTITY);
        }

        ENTITY.setUniqueId(playerId);
//        updateProperties(ENTITY, gameProfile);
    }

    @Override
    public void open() {
        super.open();
        if (activePage == null) {
            InventoryPage page = (InventoryPage) pageLayout.getChild(0);
            page.open();
        } else {
            activePage.open();
        }
    }

}
