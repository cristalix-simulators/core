package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.message.queue.DeferredMessageHandler;
import dev.matswuuu.message.queue.QueueInfo;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

@SuppressWarnings({"unchecked", "rawtypes"})
public class ModLoadedEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;
    private final DeferredMessageHandler deferredMessageHandler;

    public ModLoadedEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer,
                                  DeferredMessageHandler deferredMessageHandler) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
        this.deferredMessageHandler = deferredMessageHandler;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Map<String, Boolean> modStates = simulatorPlayer.getModStates();

        deferredMessageHandler.getQueueInfos().stream()
                .flatMap(queueInfo -> queueInfo.mods().stream())
                .forEach(modName -> modStates.put(modName, false));
        if (Wada.get() != null) {
            modStates.put("wada", false);
        }
    }

    private void onModLoaded(Player player, String modName) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayer.getModStates().put(modName, true);
        simulatorPlayerInitializer.initializeMods(simulatorPlayer);
    }

    @EventHandler
    public void onEvent(ModLoadedEvent event) {
        onModLoaded(event.getPlayer(), event.getModName());
    }

    @EventHandler
    public void onWadaLoaded(PlayerWadaLoaded event) {
        onModLoaded(event.getPlayer(), "wada");
    }

}
