package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.RarityHighlight;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class SlotElement extends CarvedRectangle {

    public static final V3 SIZE = new V3(100, 100);

    @Getter
    private final Image spinImage;

    public SlotElement(LootBoxMenu menu, LootBoxReward reward) {
        this.spinImage = new Image(SimulatorTexture.SPIN)
                .setSize(new V3(128, 128))
                .setOriginAndAlign(Relative.CENTER)
                .setEnabled(false);
        spinImage.registerEvent(PreRenderEvent.class, event -> {
            float ticks = Enginex.getPartialTicks();
            spinImage.addRotation(0, 0, ticks * 0.75);
        });

        CompoundDisplay compoundDisplay = new CompoundDisplay()
                .apply(reward.getDefinition().getDisplay())
                .setSize(new V3(64, 64))
                .setOriginAndAlign(Relative.CENTER);

        RarityHighlight rarityHighlight = new RarityHighlight();
        rarityHighlight.setSize(SIZE);
        Color rarityColor = menu.getRarityColorProvider().apply(reward);
        rarityHighlight.getImage()
                .setTexture(SimulatorTexture.BACKGROUND_3)
                .setColor(rarityColor)
                .setSize(new V3(250, 100));

        setOutlineGradientHeight(0.15);
        setOutlineGradientColor(rarityColor);
        setColor(AbstractMenu.BACKGROUND_COLOR);
        setSize(SIZE);
        addChild(spinImage, compoundDisplay, rarityHighlight);
        RewardQuantity.addTo(this, reward);
        Tooltip.add(this, () -> Tooltip.update(reward.getDefinition()));
    }

}
