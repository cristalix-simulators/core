package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.ItemDisplay;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.TextureDisplay;
import dev.xdark.clientapi.item.ItemStack;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.item.ItemRender;
import gg.cristalix.enginex.element.model.type.UIBedrockModel;
import gg.cristalix.enginex.math.V3;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class CompoundDisplay extends AbstractElement<CompoundDisplay> {

    private Image image;
    private ItemRender itemRender;
    private UIBedrockModel model;

    public CompoundDisplay() {

    }

    public void reset() {
        removeChild(image, itemRender, model);
    }

    public CompoundDisplay setTexture(String texture) {
        if (image == null) image = new Image();
        image.setTexture(texture);
        removeChild(itemRender, model);
        addChild(image);
        return this;
    }

    public CompoundDisplay setItem(ItemStack itemStack) {
        if (itemRender == null) itemRender = new ItemRender();
        itemRender.setItem(itemStack);
        removeChild(itemRender, model);
        addChild(image);
        return this;
    }

    public CompoundDisplay setModel(String modelPath) {
        if (model == null) model = new UIBedrockModel(modelPath);
        removeChild(itemRender, model);
        addChild(image);
        return this;
    }
    
    public CompoundDisplay apply(GameObject object) {
        TextureDisplay textureDisplay = object.getTextureDisplay();
        ItemDisplay itemDisplay = object.getItemDisplay();
        ModelDisplay modelDisplay = object.getModelDisplay();

        if (textureDisplay != null && textureDisplay.isValid()) {
            setTexture(textureDisplay.getPath());
        } else if (itemDisplay != null && itemDisplay.isValid()) {
            setItem(itemDisplay.getItem());
        } else if (modelDisplay != null && modelDisplay.isValid()) {
            setModel(modelDisplay.getPath());
        }

        return this;
    }

    @Override
    public CompoundDisplay setSize(V3 size) {
        if (image != null) image.setSize(size);
        if (itemRender != null) itemRender.setSize(size);
        if (model != null) model.setSize(size);
        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
