package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.function.Consumer;

public class RarityHighlight extends Mask {

    @Getter
    private final Image image = new Image();

    public RarityHighlight() {
        addChild(image);
    }

    public RarityHighlight setTexture(ResourceLocation texture, V3 size) {
        image.setTexture(texture);
        image.setSize(size);
        return this;
    }

    public RarityHighlight setRarityColor(Color color) {
        image.setColor(color);
        return this;
    }

    public RarityHighlight setTextureOriginAndAlign(V3 textureOrigin, V3 textureAlign) {
        image.setOrigin(textureOrigin);
        image.setAlign(textureAlign);
        return this;
    }

    public RarityHighlight setTextureOriginAndAlign(V3 textureOriginAndAlign) {
        return setTextureOriginAndAlign(textureOriginAndAlign, textureOriginAndAlign);
    }

    public RarityHighlight setTextureOffset(V3 textureOffset) {
        image.setPos(textureOffset);
        return this;
    }

}
