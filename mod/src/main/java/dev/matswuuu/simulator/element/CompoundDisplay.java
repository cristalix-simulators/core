package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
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
    private Text text;

    private ModelDisplay modelDisplay;

    public CompoundDisplay() {

    }

    public void reset() {
        removeChild(image, itemRender, model, text);
    }

    public CompoundDisplay setTexture(String texture) {
        if (texture.startsWith("http")) {
            String path = "storage:" + texture;
            Enginex.getMinecraft().execute(() ->
                    Enginex.getTextureManager().loadDynamicTextureFromUrl(texture, path).thenAccept(this::setTexture)
            );
            return this;
        } else {
            return setTexture(ResourceLocation.of(texture));
        }
    }

    public CompoundDisplay setTexture(ResourceLocation texture) {
        if (image == null) {
            image = SimulatorTexture.image(texture)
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
        if (text != null) {
            removeChild(text);
        }

        return this;
    }

    public CompoundDisplay setItem(ItemStack itemStack) {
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
        if (text != null) {
            removeChild(text);
        }

        return this;
    }

    public CompoundDisplay setText(TextDisplay textDisplay) {
        if (text == null) {
            text = new Text()
                    .setSize(getSize());
        }
        text.setValue(textDisplay.getText());
        if (textDisplay.getFont() != null) {
            text.setFont(textDisplay.getFont());
        }
        addChild(text);

        if (model != null) {
            removeChild(model);
        }
        if (itemRender != null) {
            removeChild(itemRender);
        }
        if (image != null) {
            removeChild(image);
        }

        return this;
    }

    public CompoundDisplay setModel(ModelDisplay modelDisplay) {
        this.modelDisplay = modelDisplay;
        if (model != null) {
            removeChild(model);
        }

        model = new UIBedrockModel(modelDisplay.getPath()){
            @Override
            public String getForceTexture() {
                return modelDisplay.getTexturePath();
            }
        };
        model.setSize(getSize());

        addChild(model);
        if (itemRender != null) {
            removeChild(itemRender);
        }
        if (image != null) {
            removeChild(image);
        }
        if (text != null) {
            removeChild(text);
        }

        model.setModelScale((float) (model.getSizeX() / modelDisplay.getBaseSize()));

        if (modelDisplay.getPath() != null) {
            model.setModelPath(modelDisplay.getPath());
        }
        if (modelDisplay.getAnimation() != null) {
            model.setAnimation(modelDisplay.getAnimation());
        }
        if (modelDisplay.getPos() != null) {
            V3 pos = MessageUtils.from(modelDisplay.getPos()).multiply(model.getModelScale() * 0.8);
            model.setModelPosition(pos);
        }
        if (modelDisplay.getRotation() != null) {
            model.setModelRotation(MessageUtils.from(modelDisplay.getRotation()));
        }

        return this;
    }

    public CompoundDisplay apply(GameObject object) {
        return apply(object.getDisplay());
    }

    public CompoundDisplay apply(Display display) {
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
        } else if (display instanceof TextDisplay) {
            TextDisplay textDisplay = (TextDisplay) display;
            if (textDisplay.isValid()) {
                setText(textDisplay);
            }
        }
        return this;
    }

    @Override
    public CompoundDisplay setSize(V3 size) {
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
        if (text != null) {
            text.setClientAutoSkip(size.getX() / 2);
        }
        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
