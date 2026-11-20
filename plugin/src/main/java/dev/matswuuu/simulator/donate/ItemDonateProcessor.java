package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;

public abstract class ItemDonateProcessor<T extends SimulatorPlayer, V> implements DonateProcessor<T, V> {

    protected abstract String getItemType();

    protected abstract long getCount();

    protected long getTotalCount(PurchaseData<V> purchaseData) {
        return getCount() * purchaseData.count();
    }

    @Override
    public PurchaseStatus canPurchase(T simulatorPlayer, PurchaseData<V> purchaseData) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        if (playerInventory.isUnlimitedType(getItemType())) {
            return PurchaseStatus.allowed();
        }

        int limit = playerInventory.getLimit(getItemType());
        long existing = playerInventory.countItem(getItemType());
        long total = getTotalCount(purchaseData);
        return total + existing >= limit
                ? PurchaseStatus.denied(SimulatorI18n.COMMON_INVENTORY_FULL)
                : PurchaseStatus.allowed();
    }

}
