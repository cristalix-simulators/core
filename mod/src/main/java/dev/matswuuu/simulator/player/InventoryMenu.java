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
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.entity.FakeEntityPlayer;
import dev.xdark.clientapi.inventory.EntityEquipmentSlot;
import dev.xdark.clientapi.item.ItemStack;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.player.PlayerModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.EntityUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

public class InventoryMenu extends AbstractMenu {

    private static final int HEIGHT = 582;
    private static final int MAX_RIGHT_PAGES = 8;
    private static final List<EntityEquipmentSlot> SLOTS = Arrays.asList(
            EntityEquipmentSlot.MAINHAND,
            EntityEquipmentSlot.OFFHAND,
            EntityEquipmentSlot.FEET,
            EntityEquipmentSlot.LEGS,
            EntityEquipmentSlot.CHEST,
            EntityEquipmentSlot.HEAD
    );

    private static FakeEntityPlayer ENTITY;

    @Getter
    private DonateModal donateModal = new DonateModal();

    @Getter
    private final VerticalLayout rightPageIconLayout;
    private final HorizontalLayout bottomPageIconLayout;
    private final VerticalLayout pageLayout;
    private final CarvedRectangle rightBlock;

    private Text nameText;
    private Flex perkLayout;
    private PlayerModel playerModel;

    @Getter
    private UUID playerId;

    @Setter
    @Getter
    private InventoryPage activePage;

    public InventoryMenu() {
        this.rightPageIconLayout = new VerticalLayout()
                .setSpacing(10);
        this.bottomPageIconLayout = new HorizontalLayout()
                .setSpacing(10)
                .setPos(new V3(0, 14))
                .setOrigin(Relative.TOP_RIGHT)
                .setAlign(Relative.BOTTOM_RIGHT);

        this.pageLayout = new VerticalLayout()
                .setPos(new V3(14, 14));

        VerticalLayout leftBlock = leftBlock();
        this.rightBlock = rightBlock();

        HorizontalLayout right = new HorizontalLayout()
                .setSpacing(10)
                .addChild(rightBlock, rightPageIconLayout);

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, right);
        getRootElement()
                .addChild(layout);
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
        playerModel.registerEvent(PreTickEvent.class, event -> {
            if (ENTITY == null) return;

            EntityPlayerSP player = Enginex.getPlayer();
            if (player == null) return;

            for (EntityEquipmentSlot slot : SLOTS) {
                ItemStack itemStack = player.getItemStackFromSlot(slot);
                ENTITY.setItemInSlot(slot, itemStack.copy());
            }
        });

        CarvedRectangle leftBackground = new CarvedRectangle()
                .setColor(BACKGROUND_COLOR)
                .setSize(new V3(436, 582))
                .addChild(nameBlock, perkLayout, playerModel);

        return new VerticalLayout()
                .setSpacing(10)
                .addChild(leftBackground);
    }

    private CarvedRectangle rightBlock() {
        return new CarvedRectangle()
                .setColor(BACKGROUND_COLOR)
                .setSize(new V3(716, HEIGHT))
                .addChild(pageLayout, bottomPageIconLayout);
    }

    public void addPage(InventoryPage page) {
        page.setSize(new V3(716 - 28, HEIGHT - 28));
        pageLayout.addChild(page);

        if (rightPageIconLayout.getChildCount() == MAX_RIGHT_PAGES) {
            bottomPageIconLayout.addChild(page.getIconElement());
            rightBlock.setSizeY(HEIGHT - 14 - 64);
            for (InventoryPage child : pageLayout.getChildren(InventoryPage.class)) {
                child.setSize(new V3(716 - 28, HEIGHT - 28 - 64 - 14));
            }
        } else {
            rightPageIconLayout.addChild(page.getIconElement());
        }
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
                raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
                onFail.run();
                return;
            }
            onUsed.run();
        });
    }

}
