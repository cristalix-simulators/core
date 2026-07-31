package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.item.ItemRender;
import gg.cristalix.enginex.element.model.type.UIBedrockModel;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import lombok.Data;
import lombok.EqualsAndHashCode;


@EqualsAndHashCode(callSuper = true)
@Data
public class WorldCompoundDisplay extends AbstractElement<WorldCompoundDisplay> {

    private Image image;
    private ItemRender itemRender;
    private WorldBedrockModel model;

    private ModelDisplay modelDisplay;

    public WorldCompoundDisplay() {
        setOrigin(new V3(0.5, 0.5, 0.5));
    }

    public void reset() {
        removeChild(image, itemRender, model);
    }

    public WorldCompoundDisplay setTexture(String texture) {
        return setTexture(ResourceLocation.of(texture));
    }

    public WorldCompoundDisplay setTexture(ResourceLocation texture) {
        if (image == null) {
            image = new Image()
                    .setSkipRenderIfTextureNotLoaded(true)
                    .setSize(getSize());
        }
        image.setTexture(texture);
        addChild(image);

        if (model != null) {
            removeChild(model);
        }
        if (itemRender != null) {
            removeChild(itemRender);
        }

        return this;
    }

    public WorldCompoundDisplay setItem(ItemStack itemStack) {
        if (itemRender == null) {
            itemRender = new ItemRender()
                    .setSize(getSize());
        }
        itemRender.setItem(itemStack);
        addChild(itemRender);

        if (model != null) {
            removeChild(model);
        }
        if (image != null) {
            removeChild(image);
        }

        return this;
    }

    public WorldCompoundDisplay setModel(ModelDisplay modelDisplay) {
        this.modelDisplay = modelDisplay;

        if (model == null) {
            model = new WorldBedrockModel(modelDisplay.getPath())
                    .setSize(getSize());
        }
        addChild(model);
        if (itemRender != null) {
            removeChild(itemRender);
        }
        if (image != null) {
            removeChild(image);
        }


        if (modelDisplay.getPath() != null) {
            model.setModelPath(modelDisplay.getPath());
        }
        if (modelDisplay.getTexturePath() != null) {
            model.replaceTexture(modelDisplay.getTexturePath());
        }
        if (modelDisplay.getAnimation() != null) {
            model.setAnimation(modelDisplay.getAnimation());
        }
        if (modelDisplay.getScale() > 0) {
            model.setScale(modelDisplay.getScale());
        }

        return this;
    }

    public WorldCompoundDisplay apply(GameObject object) {
        return apply(object.getDisplay());
    }

    public WorldCompoundDisplay apply(Display display) {
        if (display instanceof TextureDisplay) {
            TextureDisplay textureDisplay = (TextureDisplay) display;
            if (textureDisplay.isValid()) {
                setTexture(textureDisplay.getPath());
            }
        } else if (display instanceof ModelDisplay) {
            ModelDisplay modelDisplay = (ModelDisplay) display;
            if (modelDisplay.isValid()) {
                setModel(modelDisplay);
            }
        } else if (display instanceof ItemDisplay) {
            ItemDisplay itemDisplay = (ItemDisplay) display;
            if (itemDisplay.isValid()) {
                setItem(itemDisplay.getItem());
            }
        }
        return this;
    }

    @Override
    public WorldCompoundDisplay setSize(V3 size) {
        if (image != null) {
            image.setSize(size);
        }
        if (itemRender != null) {
            itemRender.setSize(size);
        }
        if (model != null) {
            model.setSize(size);
            setModel(modelDisplay);
        }
        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
