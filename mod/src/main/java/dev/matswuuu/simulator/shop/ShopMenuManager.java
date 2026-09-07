package dev.matswuuu.simulator.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.shop.payload.OpenShopMenuPayload;
import gg.cristalix.enginex.Enginex;
import lombok.Getter;

public class ShopMenuManager implements Bean {

    @Getter
    private ShopMenu menu;

    @Override
    public void init() {
        this.menu = new ShopMenu();

        MessageService.registerListener(
                OpenShopMenuPayload.class, OpenShopMenuPayload.CHANNEL,
                payload -> {
                    String selectedProduct = null;
                    double scrollProgress = 0;
                    if (Enginex.getCurrentScreen() instanceof ShopMenu
                            && payload.getShop().getId().equals(menu.getShop().getId())) {
                        selectedProduct = menu.getSelectedElement().getProduct().getGameObject().getName();
                        scrollProgress = menu.getProductScroll().getScrollProgress();
                    }

                    menu.setShop(payload.getShop());
                    menu.updateBalance(payload.getPlayerResources());
                    menu.open();

                    if (selectedProduct != null) {
                        menu.setSelected(selectedProduct);
                        menu.getProductScroll().setScrollProgress(scrollProgress);
                    }
                }
        );
    }

}
