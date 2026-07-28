package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface DonateProcessor<T extends SimulatorPlayer> {

    boolean process(T simulatorPlayer, PurchaseData purchaseData);

}
