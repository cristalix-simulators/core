package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.RarityHighlight;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.lootbox.payload.BanLootBoxRewardPayload;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.element.ButtonRightActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.text.DecimalFormat;

public class RewardPreviewElement extends Button {

    private static final DecimalFormat FORMAT = new DecimalFormat("#.#######");
    public static final V3 SIZE = new V3(108, 138);

    private final LootBoxMenu menu;
    private final Image banImage;

    private boolean banned;

    public RewardPreviewElement(LootBoxMenu menu, LootBoxReward reward) {
        this.menu = menu;

        CompoundDisplay compoundDisplay = new CompoundDisplay()
                .apply(reward.getGameObject())
                .setSize(new V3(64, 64))
                .setPosY(28)
                .setOriginAndAlign(Relative.TOP);
        this.banImage = new Image(SimulatorTexture.BAN)
                .setSize(new V3(72, 72))
                .setPos(new V3(0, 18))
                .setOriginAndAlign(Relative.TOP)
                .setEnabled(false);

        Text probabilityText = new Text(FORMAT.format(reward.getProbability() * 100) + "%")
                .setOriginAndAlign(Relative.CENTER);

        CarvedRectangle probabilityCarved = new CarvedRectangle()
                .setCarveCorners(false, false, true, true)
                .setCarveOutlines(false, false, false, false)
                .setColor(Palette.BLACK_62)
                .setSize(new V3(SIZE.getX() - 4, 30))
                .setPosY(-2)
                .setOriginAndAlign(Relative.BOTTOM)
                .addChild(probabilityText);

        Color rarityColor = menu.getRarityColorProvider().apply(reward);
        RarityHighlight rarityHighlight = new RarityHighlight();
        rarityHighlight.setSize(SIZE);
        rarityHighlight.getImage()
                .setTexture(SimulatorTexture.BACKGROUND_3)
                .setColor(rarityColor)
                .setSize(new V3(250, 100))
                .setOriginAndAlign(Relative.BOTTOM);

        setOutlineGradientHeight(0.15);
        setOutlineGradientColor(rarityColor);
        setButtonColor(ButtonColor.GRAY_62);
        setSize(SIZE);
        setOriginAndAlign(Relative.CENTER);
        addChild(compoundDisplay, probabilityCarved, banImage, rarityHighlight);

        registerEvent(ButtonRightActionEvent.class, event -> {
            setBanned(!banned);

            LootBox lootBox = menu.getLootBox();
            if (lootBox.getSettings().isEnableBan()) {
                BanLootBoxRewardPayload payload = new BanLootBoxRewardPayload(
                        lootBox.getId(), reward.getGameObject().getName(), banned);
                MessageService.get().sendJson("sim:lb-ban-rew", payload);
            }
        });
        Tooltip.add(this, () -> Tooltip.update(reward.getGameObject()));

        PlayerLootBoxData playerData = menu.getPlayerData();
        setBanned(playerData.getBannedRewards().contains(reward.getGameObject().getName()));
    }

    public void setBanned(boolean banned) {
        if (!menu.getLootBox().getSettings().isEnableBan()) return;
        this.banned = banned;
        banImage.setEnabled(banned);
    }

}
