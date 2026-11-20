package dev.matswuuu.simulator.shop.handler;

import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.shop.ShopProduct;

public interface ShopHandler<T extends SimulatorPlayer> {

    boolean supports(T simulatorPlayer, ShopProduct product);

    default PurchaseStatus canPurchase(T simulatorPlayer, ShopProduct product, BigNumber amount) {
        return PurchaseStatus.allowed();
    }

    boolean proceedPurchase(T simulatorPlayer, ShopProduct product, BigNumber amount);

}
