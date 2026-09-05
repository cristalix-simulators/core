package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.RarityHighlight;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.rare.Rarity;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class GlossaryPreviewElement extends Button {

    public static final V3 PREVIEW_ELEMENT_SIZE = new V3(464 - 28 - 14, 68);

    @Getter
    private final ObjectData objectData;

    public GlossaryPreviewElement(ObjectData objectData) {
        this.objectData = objectData;
        boolean available = objectData.isAvailable();

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(48, 48))
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);
        if (available) {
            display.apply(objectData.getDisplay());
        } else {
            display.setTexture(SimulatorTexture.LOCK);
        }

        String location = objectData.getLocation() == null ? "" : objectData.getLocation();
        Text nameText = new Text(available ? objectData.getDisplayName() : "Недоступно")
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.16);
        Text locationText = new Text(available ? "§7" + location : "");

        Rarity rarity = objectData.getRarity();
        if (rarity != null) {
            Color rarityColor = HasRarityElement.fromRarity(rarity);
            RarityHighlight rarityHighlight = new RarityHighlight();
            rarityHighlight.setTexture(SimulatorTexture.BACKGROUND_2, new V3(101, 40).multiply(4))
                    .setRarityColor(rarityColor == null ? null : rarityColor.alpha(0.62))
                    .setTextureOriginAndAlign(Relative.CENTER, Relative.RIGHT)
                    .setTextureOffset(new V3(-28, 14))
                    .setSize(PREVIEW_ELEMENT_SIZE);
            addChild(rarityHighlight);
        }

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(display.getPosX() + display.getSizeX() + 14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(nameText, locationText);

        setButtonColor(
                ButtonColor.GRAY_62
                        .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withActiveOutlineColor(Palette.BLUE)
                        .withHoverOutlineColor(Palette.BLUE_LIGHT)
                        .withNonActiveOutlineColor(Palette.BLUE)
        );
        setSize(PREVIEW_ELEMENT_SIZE);
        addChild(display, layout);
    }

    @Override
    public Button setActiveInstant(boolean isActive) {
        Animation.stop(this, "change_color");
        setOutlineColor(null);
        return super.setActiveInstant(isActive);
    }

}