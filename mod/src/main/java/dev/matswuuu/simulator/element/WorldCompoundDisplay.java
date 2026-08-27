package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.xdark.clientapi.item.ItemStack;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.RenderItem;
import dev.xdark.clientapi.render.model.ItemCameraTransforms;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.item.ItemRender;
import gg.cristalix.enginex.element.model.type.UIBedrockModel;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.lwjgl.opengl.GL11;


@EqualsAndHashCode(callSuper = true)
@Data
public class WorldCompoundDisplay extends AbstractElement<WorldCompoundDisplay> {

    private Image image;
    private ItemRender itemRender;
    private WorldBedrockModel model;
    private Text text;

    private ModelDisplay modelDisplay;

    public WorldCompoundDisplay() {
        setOrigin(new V3(0.5, 0.5, 0.5));
    }

    public void reset() {
        removeChild(image, itemRender, model, text);
    }

    public WorldCompoundDisplay setTexture(String texture) {
        return setTexture(ResourceLocation.of(texture));
    }

    public WorldCompoundDisplay setTexture(ResourceLocation texture) {
        if (image == null) {
            image = SimulatorTexture.image(texture)
                    .setSize(getSize());
        }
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

    public WorldCompoundDisplay setItem(ItemStack itemStack) {
        if (itemRender == null) {
            itemRender = new ItemRender(){
                @Override
                public void render(double partialTicks, double mouseX, double mouseY) {
                    GlStateManager.pushMatrix();
                    GlStateManager.scale(getSize().getX() / 16.0d, getSize().getY() / 16.0d, 1);
                    Palette.WHITE.apply();

                    boolean isDepth = GlStateManager.glGetBoolean(GL11.GL_DEPTH_TEST);
                    GlStateManager.enableDepth();
                    GlStateManager.enableBlend();
                    GlStateManager.enableRescaleNormal();
                    GlStateManager.enableAlpha();
                    GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    RenderItem renderItem = Enginex.getClientApi().renderItem();
                    renderItem.renderItem(getItem(), ItemCameraTransforms.Type.HEAD);

                    GlStateManager.popMatrix();
                    GlStateManager.disableBlend();
                    if (!isDepth)
                        GlStateManager.disableDepth();
                }
            }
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

    public WorldCompoundDisplay setText(TextDisplay textDisplay) {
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

    public static WorldBedrockModel createModel(ModelDisplay modelDisplay) {
        WorldBedrockModel model = new WorldBedrockModel(modelDisplay.getPath()){
            @Override
            public String getForceTexture() {
                return modelDisplay.getTexturePath();
            }
        };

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

        return model;
    }

    public WorldCompoundDisplay setModel(ModelDisplay modelDisplay) {
        this.modelDisplay = modelDisplay;
        if (model != null) {
            removeChild(model);
        }

        model = createModel(modelDisplay);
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
        } else if (display instanceof TextDisplay) {
            TextDisplay textDisplay = (TextDisplay) display;
            if (textDisplay.isValid()) {
                setText(textDisplay);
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
        if (text != null) {
            text.setClientAutoSkip(size.getX() / 2);
        }
        setRenderSize(size);
        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
