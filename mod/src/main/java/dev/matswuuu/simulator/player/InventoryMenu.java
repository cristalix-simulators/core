package dev.matswuuu.simulator.player;

import com.mojang.authlib.GameProfile;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.number.BigNumber;
import dev.xdark.clientapi.entity.FakeEntityPlayer;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.player.PlayerModel;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.EntityUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.Collection;
import java.util.UUID;

public class InventoryMenu extends AbstractMenu {

    private static FakeEntityPlayer ENTITY;

    @Getter
    private DonateModal donateModal = new DonateModal();
    private double bodyWidth = 716;
    private double bodyHeight = 552;
    private CarvedRectangle leftBackground;
    private CarvedRectangle rightBackground;

    @Getter
    private final VerticalLayout pageIconLayout;
    private final VerticalLayout pageLayout;
    private Text nameText;
    private Flex perkLayout;
    private PlayerModel playerModel;

    @Getter
    private UUID playerId;

    @Setter
    @Getter
    private InventoryPage activePage;

    public InventoryMenu() {
        this.pageIconLayout = new VerticalLayout()
                .setSpacing(10);
        this.pageLayout = new VerticalLayout()
                .setPos(new V3(14, 14));

        VerticalLayout leftBlock = leftBlock();
        CarvedRectangle rightBlock = rightBlock();

        HorizontalLayout horizontalLayout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock, pageIconLayout);
        getRootElement()
                .addChild(horizontalLayout);
        addModals(donateModal);
        setCloseKeys(SimulatorMod.OPEN_INVENTORY);
    }

    private VerticalLayout leftBlock() {
        this.nameText = new Text("\uF03A")
                .setPos(new V3(14, 14));
        CarvedRectangle nameBlock = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setCarveOutlines(false, false, true, false)
                .setSize(new V3(436, 16 + 14 * 2))
                .setColor(BACKGROUND_COLOR)
                .setOriginAndAlign(Relative.TOP)
                .addChild(nameText);

        this.perkLayout = new Flex(LayoutPriority.HORIZONTAL, 436 - 20)
                .setSpacing(8)
                .setPos(new V3(10, nameBlock.getPosY() + nameBlock.getSizeY() + 10));

        this.playerModel = new PlayerModel()
                .setOriginAndAlign(Relative.BOTTOM)
                .setScaleModel(164)
                .setCursorFocused(true)
                .p13nRender(true)
                .setPosition(new V3(0, -28));

        this.leftBackground = new CarvedRectangle()
                .setColor(BACKGROUND_COLOR)
                .setSize(new V3(436, 552))
                .addChild(nameBlock, perkLayout, playerModel);

        return new VerticalLayout()
                .setSpacing(10)
                .addChild(leftBackground);
    }

    private CarvedRectangle rightBlock() {
        rightBackground = new CarvedRectangle()
                .setColor(BACKGROUND_COLOR)
                .setSize(new V3(716, 552))
                .addChild(pageLayout);
        return rightBackground;
    }

    public void setBodySize(double width, double height) {
        if (width <= 28 || height <= 28) {
            throw new IllegalArgumentException("Inventory body size is too small");
        }

        bodyWidth = width;
        bodyHeight = height;

        leftBackground.setSizeY(height);
        rightBackground.setSize(new V3(width, height));

        for (InventoryPage page : pageLayout.getChildren(InventoryPage.class)) {
            page.setContentSize(width - 28, height - 28);
        }
    }

    public void addPage(InventoryPage page) {
        page.setContentSize(bodyWidth - 28, bodyHeight - 28);
        pageLayout.addChild(page);
        pageIconLayout.addChild(page.getIconElement());
    }

    public void setPlayer(UUID playerId,
                          String playerName,
                          GameProfile gameProfile,
                          Collection<Perk> perks) {
        this.playerId = playerId;
        nameText.setValue(playerName);

        if (ENTITY == null) {
            ENTITY = EntityUtil.createFakePlayer();
            playerModel.setEntityPlayer(ENTITY);
        }

        perkLayout.clearChildren();
        for (Perk perk : perks) {
            CompoundDisplay display = new CompoundDisplay()
                    .setSize(new V3(42, 42))
                    .apply(perk);
            System.out.println(perk + " " + perk.getExtraDescription());
            Tooltip.add(display, () -> Tooltip.update(perk));
            perkLayout.addChild(display);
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

    public void useItem(String itemName,
                        BigNumber quantity,
                        Runnable onUsed,
                        Runnable onFail) {
        MessageService.get().sendAndAwait(
                UseItemPayload.CHANNEL,
                new UseItemPayload(itemName, quantity),
                UseItemPayload.RESPONSE_CHANNEL,
                UseItemPayload.class
        ).whenComplete((response, throwable) -> {
            if (throwable != null) {
                LoggerUtils.error("Unexpected error while using item", throwable);
                raiseError("§cПроизошла непредвиденная ошибка");
                onFail.run();
                return;
            }
            onUsed.run();
        });
    }

}
