package dev.matswuuu.simulator.donate;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;

public interface DonateProcessor<T extends SimulatorPlayer> {

    boolean process(T simulatorPlayer, PurchaseData purchaseData);

}
