package dev.matswuuu.simulator.player.listener;

import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.message.queue.DeferredMessageHandler;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.cristalix.core.data.event.PlayerDataLoadEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings({"unchecked", "rawtypes"})
public class ModLoadedEventListener implements Listener {

    private final SimulatorPlayerInitializer simulatorPlayerInitializer;
    private final DeferredMessageHandler deferredMessageHandler;
    private final Map<UUID, Set<String>> pendingLoadedMods = new HashMap<>();

    public ModLoadedEventListener(SimulatorPlayerInitializer<?> simulatorPlayerInitializer,
                                  DeferredMessageHandler deferredMessageHandler) {
        this.simulatorPlayerInitializer = simulatorPlayerInitializer;
        this.deferredMessageHandler = deferredMessageHandler;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerJoin(PlayerJoinEvent event) {
        SimulatorPlayer simulatorPlayer = event.getPlayer().getBungeePlayer();
        if (simulatorPlayer != null) {
            initializeModStates(simulatorPlayer);
        }
    }

    // Runs after PlayerDataLoadEventListener has attached the simulator player.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDataLoad(PlayerDataLoadEvent event) {
        Player player = event.getPlayer();
        Set<String> loadedMods = pendingLoadedMods.remove(player.getUniqueId());
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null || loadedMods == null) return;

        initializeModStates(simulatorPlayer);
        Map<String, Boolean> modStates = simulatorPlayer.getModStates();
        loadedMods.forEach(modName -> modStates.put(modName, true));
        simulatorPlayerInitializer.initializeMods(simulatorPlayer);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        pendingLoadedMods.remove(event.getPlayer().getUniqueId());
    }

    private void initializeModStates(SimulatorPlayer simulatorPlayer) {
        Map<String, Boolean> modStates = simulatorPlayer.getModStates();
        deferredMessageHandler.getQueueInfos().stream()
                .flatMap(queueInfo -> queueInfo.mods().stream())
                .forEach(modName -> modStates.putIfAbsent(modName, false));
        if (Wada.get() != null) {
            modStates.putIfAbsent("wada", false);
        }
    }

    private void onModLoaded(Player player, String modName) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) {
            pendingLoadedMods.computeIfAbsent(player.getUniqueId(), _ -> new HashSet<>()).add(modName);
            return;
        }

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
