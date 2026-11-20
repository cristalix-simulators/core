package dev.matswuuu.simulator.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.payload.BuyShopProductPayload;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import gg.cristalix.i18n.I18n;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public abstract class ShopInfoElement extends Container {

    public static final V3 SIZE = new V3(422, 578);

    protected final AmountInput amountInput;
    protected final Button buyButton;
    protected final VerticalLayout bottomLayout;

    protected ShopProduct selectedProduct;
    private ShopProductState state;

    @Setter
    private Shop shop;

    public ShopInfoElement() {
        this.amountInput = new AmountInput();
        amountInput.setSize(new V3(SIZE.getX(), 38));
        amountInput.setChangeListener(amount -> updateButtonText());

        this.buyButton = new Button()
                .setSize(new V3(SIZE.getX(), 38));
        buyButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            buyButton.setActiveInstant(false);
            BuyShopProductPayload payload = new BuyShopProductPayload(
                    shop.getId(),
                    selectedProduct.getGameObject().getName(),
                    amountInput.getAmount().atLeast(new BigNumber(1))
            );
            MessageService.get().sendJson(BuyShopProductPayload.CHANNEL, payload);
        });

        this.bottomLayout = new VerticalLayout()
                .setSpacing(14)
                .setOriginAndAlign(Relative.BOTTOM)
                .addChild(
                        AbstractMenu.getBlock(SimulatorI18n.of(SimulatorI18n.SHOP_QUANTITY), SIZE.getX(), amountInput),
                        buyButton
                );

        setSize(SIZE);
        addChild(bottomLayout);
    }

    public void select(ShopProduct product) {
        this.selectedProduct = product;
    }

    public <T extends GameObject & CountableItem> ShopProductState getState(Collection<? extends T> balance,
                                                                            ShopProduct product) {
        return getState(balance, product, null);
    }

    public <T extends GameObject & CountableItem> ShopProductState getState(Collection<? extends T> balance,
                                                                            ShopProduct product,
                                                                            BigNumber boughtQuantity) {
        if (product.isLimitExceeded(boughtQuantity)) return ShopProductState.LIMIT_EXCEEDED;
        return product.canBuy(balance, boughtQuantity)
                ? ShopProductState.CAN_BUY : ShopProductState.NOT_ENOUGH_RESOURCES;
    }

    public <T extends GameObject & CountableItem> void updateState(Collection<? extends T> balance,
                                                                   ShopProduct product,
                                                                   BigNumber boughtQuantity,
                                                                   BigNumber maxQuantity) {
        BigNumber max = maxQuantity == null ? BigNumber.ZERO : maxQuantity;
        ShopProductState state = getState(balance, product, boughtQuantity);
        // Affordable and within the purchase limit, so the only cap left is the server's inventory limit
        if (state == ShopProductState.CAN_BUY && max.lessThan(1)) {
            state = ShopProductState.INVENTORY_FULL;
        }
        this.state = state;
        buyButton.setButtonColorInstant(state.getButtonColor());
        buyButton.setActiveInstant(state.isActive());

        amountInput.setMin(new BigNumber(1));
        amountInput.setMax(max);
        amountInput.setEnabled(max.greaterThan(1));
        amountInput.setAmount(new BigNumber(1));
        updateButtonText();
    }

    private void updateButtonText() {
        if (state == null || selectedProduct == null) return;
        if (state != ShopProductState.CAN_BUY || selectedProduct.getPrice().isEmpty()) {
            buyButton.setText(state.getText());
            return;
        }

        BigNumber amount = amountInput.getAmount().atLeast(new BigNumber(1));
        List<String> prices = new ArrayList<>();
        for (GameObject price : selectedProduct.getPrice()) {
            BigNumber quantity = ((CountableItem) price).getQuantity();
            String formatted = ResourceLayout.formatQuantity(price, quantity == null ? null : quantity.multiply(amount));
            prices.add(getPriceLabel(price) + " " + TextUtil.getLocalizedText(formatted));
        }
        buyButton.setText(SimulatorI18n.of(SimulatorI18n.SHOP_BUY_PRICE, String.join(", ", prices)));
    }

    /**
     * The resource's glyph, or the item's display name when it has none.
     */
    private String getPriceLabel(GameObject price) {
        if (price instanceof GameResource) {
            TextDisplay textDisplay = ((GameResource) price).getTextDisplay();
            if (textDisplay != null && textDisplay.isValid()) {
                return TextUtil.getLocalizedText(textDisplay.getText());
            }
        }
        return TextUtil.getLocalizedText(price.getDisplayName());
    }

}
