package dev.matswuuu.simulator.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.payload.BuyShopProductPayload;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.Collection;

public abstract class ShopInfoElement extends Container {

    public static final V3 SIZE = new V3(422, 578);

    protected final Button buyButton;
    protected ShopProduct selectedProduct;

    @Setter
    private Shop shop;

    public ShopInfoElement() {
        this.buyButton = new Button()
                .setSize(new V3(SIZE.getX(), 38))
                .setOriginAndAlign(Relative.BOTTOM);
        buyButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            buyButton.setActiveInstant(false);
            BuyShopProductPayload payload = new BuyShopProductPayload(
                    shop.getId(),
                    selectedProduct.getGameObject().getName()
            );
            MessageService.get().sendJson(BuyShopProductPayload.CHANNEL, payload);
        });

        setSize(SIZE);
        addChild(buyButton);
    }

    public void select(ShopProduct product) {
        this.selectedProduct = product;
    }

    public ShopProductState getState(Collection<GameResource> playerResources,
                                     ShopProduct product) {
        return getState(playerResources, product, null);
    }

    public ShopProductState getState(Collection<GameResource> playerResources,
                                     ShopProduct product,
                                     BigNumber boughtQuantity) {
        if (product.isLimitExceeded(boughtQuantity)) return ShopProductState.LIMIT_EXCEEDED;
        return product.canBuy(playerResources, boughtQuantity)
                ? ShopProductState.CAN_BUY : ShopProductState.NOT_ENOUGH_RESOURCES;
    }

    public void updateState(Collection<GameResource> playerResources, ShopProduct product) {
        updateState(playerResources, product, null);
    }

    public void updateState(Collection<GameResource> playerResources,
                            ShopProduct product,
                            BigNumber boughtQuantity) {
        ShopProductState state = getState(playerResources, product, boughtQuantity);
        buyButton.setButtonColorInstant(state.getButtonColor());
        buyButton.setText(state.getText());
        buyButton.setActiveInstant(state.isActive());
    }

}
