package dev.matswuuu.simulator.guide.listener;

import dev.matswuuu.simulator.guide.HintStageHandler;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

public class HintWorldChangeListener implements Listener {

    private final HintStageHandler hintStageHandler;

    public HintWorldChangeListener(HintStageHandler hintStageHandler) {
        this.hintStageHandler = hintStageHandler;
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        SimulatorPlayer simulatorPlayer = event.getPlayer().getBungeePlayer();
        hintStageHandler.onWorldChanged(simulatorPlayer);
    }

}
