package dev.matswuuu.simulator.shop;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.RarityHighlight;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

import java.util.Collection;

@Getter
public class ShopProductElement extends Button {

    private final ShopProduct product;

    private final CompoundDisplay display;
    private final CarvedRectangle quantityCarved;
    private final Container leftContainer;

    private final Rectangle separator;

    private final VerticalLayout textLayout;
    private final ResourceLayout priceLayout;
    private final Container rightContainer;
    private RarityHighlight rarityHighlight;

    public ShopProductElement(ShopProduct product) {
        this.product = product;
        GameObject gameObject = product.getGameObject();

        this.display = new CompoundDisplay()
                .setPos(new V3(0, 10))
                .setOriginAndAlign(Relative.TOP)
                .apply(gameObject);
        Tooltip.add(display, () -> Tooltip.update(gameObject));

        Text quantityText = new Text(BigNumber.format(product.getQuantity()))
                .setTooltip("Количество")
                .setOriginAndAlign(Relative.CENTER);
        this.quantityCarved = new CarvedRectangle()
                .setCarveCorners(false, false, false, true)
                .setCarveOutlines(true, false, false, false)
                .setColor(Palette.BLACK_28)
                .setOutlineColor(Palette.GRAY_28)
                .setSize(new V3(0, 32))
                .setPos(new V3(getOutline(), -getOutline()))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .addChild(quantityText);
        this.leftContainer = new Container()
                .addChild(display, quantityCarved);

        this.separator = new Rectangle()
                .setColor(Palette.GRAY_28)
                .setSizeX(2);

        Text nameText = new Text(gameObject.getDisplayName())
                .setScale(1.16)
                .setFont(Font.MINECRAFT_FIVE);
        Text descriptionText = new Text(TextUtil.truncateMessage(gameObject.getDescription(), 360, false))
                .setLineHeight(18)
                .setClientAutoSkip(200)
                .setColor(MinecraftColor.MINECRAFT_7);
        this.textLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(10, 10))
                .addChild(nameText, descriptionText);

        this.priceLayout = new ResourceLayout();
        priceLayout.setSpacing(8)
                .setPos(new V3(10, -10))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);

        this.rightContainer = new Container()
                .addChild(textLayout, priceLayout);
        HorizontalLayout layout = new HorizontalLayout()
                .addChild(leftContainer, separator, rightContainer);

        if (gameObject instanceof HasRarity) {
            Color rarityColor = HasRarityElement.fromRarity(((HasRarity) gameObject).getRarity());
            this.rarityHighlight = new RarityHighlight();
            rarityHighlight.setTexture(SimulatorTexture.BACKGROUND_2, new V3(101, 40).multiply(5))
                    .setRarityColor(rarityColor == null ? null : rarityColor.alpha(0.62))
                    .setTextureOriginAndAlign(Relative.CENTER, Relative.RIGHT)
                    .setTextureOffset(new V3(-28, 14));
            rightContainer.addChild(rarityHighlight);
        }

        setButtonColor(
                ButtonColor.GRAY_62
                        .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
                        .withActiveOutlineColor(Palette.BLUE)
                        .withHoverOutlineColor(Palette.BLUE_LIGHT)
                        .withNonActiveOutlineColor(Palette.BLUE)
        );
        addChild(layout);
    }

    @Override
    public Button setSize(V3 size) {
        if (display != null) {
            double height = size.getY();
            display.setSize(new V3(height - 20 - quantityCarved.getSizeY(), height - 20 - quantityCarved.getSizeY()));
            quantityCarved.setSizeX(height - separator.getSizeX());
            leftContainer.setSize(new V3(height, height));
            separator.setSizeY(height);
            rightContainer.setSize(size.subtract(new V3(leftContainer.getSizeX() + separator.getSizeX(), getOutline() * 2)));
            if (rarityHighlight != null) {
                rarityHighlight.setSize(rightContainer.getSize());
            }
        }
        return super.setSize(size);
    }

    public void updateState(Collection<GameResource> balance) {
        priceLayout.setResources(product.getResourcePrice(), balance);
    }

}
