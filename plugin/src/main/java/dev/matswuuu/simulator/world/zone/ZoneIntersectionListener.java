package dev.matswuuu.simulator.world.zone;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Getter
public abstract class ZoneIntersectionListener<T extends SimulatorPlayer> {

    private final Set<UUID> playersInZone = new HashSet<>();

    public ZoneIntersectionListener() {

    }

    public abstract boolean isIntersecting(T simulatorPlayer);

    public abstract void onEnter(T simulatorPlayer);

    public abstract void onExit(T simulatorPlayer);

    protected Collection<T> getPlayers() {
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::<T>getBungeePlayer)
                .collect(Collectors.toSet());
    }

    public void updateState() {
        Collection<T> players = getPlayers();
        Set<UUID> currentPlayers = new HashSet<>();

        for (T player : players) {
            if (player == null || !isIntersecting(player)) {
                continue;
            }

            UUID playerId = player.getId();
            currentPlayers.add(playerId);

            if (!playersInZone.contains(playerId)) {
                onEnter(player);
            }
        }

        for (UUID playerId : playersInZone) {
            if (!currentPlayers.contains(playerId)) {
                T simulatorPlayer = SimulatorPlayer.get(playerId);
                if (simulatorPlayer != null) {
                    onExit(simulatorPlayer);
                }
            }
        }

        playersInZone.clear();
        playersInZone.addAll(currentPlayers);
    }

}
