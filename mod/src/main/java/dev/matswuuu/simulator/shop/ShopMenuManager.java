package dev.matswuuu.simulator.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.shop.payload.OpenShopMenuPayload;
import gg.cristalix.enginex.Enginex;
import lombok.Getter;

public class ShopMenuManager implements Bean {

    @Getter
    private final ShopMenu menu = new ShopMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenShopMenuPayload.class, OpenShopMenuPayload.CHANNEL,
                payload -> {
                    String selectedProduct = null;
                    double scrollProgress = 0;
                    int loadedProductsCount = 0;
                    if (Enginex.getCurrentScreen() instanceof ShopMenu
                            && payload.getShop().getId().equals(menu.getShop().getId())) {
                        selectedProduct = menu.getSelectedElement().getProduct().getGameObject().getName();
                        scrollProgress = menu.getProductScroll().getScrollProgress();
                        loadedProductsCount = menu.getLoadedProductsCount();
                    }

                    menu.setShop(payload.getShop());
                    menu.updateBalance(payload.getPlayerResources(), payload.getBoughtProducts(), payload.getMaxQuantities());
                    menu.open();

                    if (selectedProduct != null) {
                        menu.ensureProductsLoaded(loadedProductsCount);
                        menu.setSelected(selectedProduct);
                        menu.getProductScroll().setScrollProgress(scrollProgress);
                    }
                }
        );
    }

}
