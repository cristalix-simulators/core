package dev.matswuuu.simulator.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.payload.BuyShopProductPayload;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.Collection;
import java.util.Objects;

public abstract class ShopInfoElement extends Container {

    public static final V3 SIZE = new V3(422, 578);

    protected final AmountInput amountInput;
    protected final Button buyButton;
    protected final VerticalLayout bottomLayout;

    protected ShopProduct selectedProduct;

    @Setter
    private Shop shop;

    public ShopInfoElement() {
        this.amountInput = new AmountInput();
        amountInput.setSize(new V3(SIZE.getX(), 38));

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

        BigNumber max = resolveMaxQuantity(playerResources, product, boughtQuantity);
        amountInput.setAmount(new BigNumber(1));
        amountInput.setMin(new BigNumber(1));
        amountInput.setMax(max);
        amountInput.setEnabled(max.greaterThan(1));
    }

    private BigNumber resolveMaxQuantity(Collection<GameResource> playerResources,
                                         ShopProduct product,
                                         BigNumber boughtQuantity) {
        BigNumber max = null;

        for (GameResource priceResource : product.getResourcePrice()) {
            GameResource resource = playerResources.stream()
                    .filter(candidate -> Objects.equals(candidate.getName(), priceResource.getName()))
                    .findFirst()
                    .orElse(null);
            if (resource == null) return BigNumber.ZERO;

            BigNumber affordable = resource.getValue()
                    .divide(priceResource.getValue())
                    .floor();
            if (max == null || affordable.lessThan(max)) {
                max = affordable;
            }
        }

        BigNumber limit = product.getLimit();
        if (limit != null && limit.greaterThan(0)) {
            BigNumber quantity = product.getQuantity();
            BigNumber bought = boughtQuantity == null ? BigNumber.ZERO : boughtQuantity;
            BigNumber remaining = limit.subtract(bought);
            BigNumber byLimit = quantity != null && quantity.greaterThan(0)
                    ? remaining.divide(quantity).floor()
                    : remaining;
            if (byLimit.lessThan(0)) {
                byLimit = BigNumber.ZERO;
            }
            if (max == null || byLimit.lessThan(max)) {
                max = byLimit;
            }
        }

        return max == null ? BigNumber.ZERO : max;
    }

}
