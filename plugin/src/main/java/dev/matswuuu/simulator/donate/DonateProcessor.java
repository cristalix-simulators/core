package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface DonateProcessor<T extends SimulatorPlayer, V> {

    boolean process(T simulatorPlayer, PurchaseData<V> purchaseData);

    default void postProcess(T simulatorPlayer, PurchaseData<V> purchaseData) {

    }

}
