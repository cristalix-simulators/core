package dev.matswuuu.simulator.lootbox.element;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.lootbox.LootBoxMenu;
import dev.matswuuu.simulator.lootbox.LootBoxReward;
import dev.matswuuu.simulator.lootbox.event.LootBoxBanItemEvent;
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

    private final LootBoxMenu lootBox;
    private final Image banImage;

    private boolean banned;

    public RewardPreviewElement(LootBoxMenu lootBox, LootBoxReward reward) {
        this.lootBox = lootBox;

        CompoundDisplay compoundDisplay = new CompoundDisplay()
                .apply(reward.getGameObject())
                .setSize(new V3(64, 64))
                .setPosY(36)
                .setOriginAndAlign(Relative.TOP);
        this.banImage = new Image(SimulatorTexture.BAN)
                .setSize(new V3(64, 64))
                .setOriginAndAlign(Relative.CENTER)
                .setEnabled(false);

        Text probabilityText = new Text(FORMAT.format(reward.getProbability() * 100) + "%")
                .setOriginAndAlign(Relative.CENTER);

        CarvedRectangle probabilityCarved = new CarvedRectangle()
                .setCarveCorners(false, false, true, true)
                .setCarveOutlines(false, false, false, false)
                .setColor(Palette.BLACK_28)
                .setSize(new V3(SIZE.getX() - 4, 30))
                .setPosY(-2)
                .setOriginAndAlign(Relative.BOTTOM)
                .addChild(probabilityText);

        setOutlineGradientHeight(0.5);
        setOutlineGradientColor(lootBox.getRarityColorProvider().apply(reward));
        setButtonColor(ButtonColor.GRAY_62);
        setSize(SIZE);
        setOriginAndAlign(Relative.CENTER);
        addChild(compoundDisplay, probabilityCarved, banImage);

        registerEvent(ButtonRightActionEvent.class, event -> setBanned(!banned));
    }

    public RewardPreviewElement setBanned(boolean banned) {
        if (!lootBox.getLootBox().getSettings().isEnableBan()) return this;

        this.banned = banned;
        banImage.setEnabled(banned);
        fireEvent(new LootBoxBanItemEvent(this, banned));
        return this;
    }

}
