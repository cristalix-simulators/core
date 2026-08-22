package dev.matswuuu.simulator.event.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.stat.StatHolder;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.world.CustomWorldData;
import dev.matswuuu.simulator.world.CustomWorldHolder;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Data
public abstract class EventPlayer implements CustomWorldHolder, VisualViewer {

    private final UUID id;
    private final Map<StatisticsKey, BigNumber> statistics = new HashMap<>();
    private int points;

    private boolean modsLoaded;

    public EventPlayer(UUID id) {
        this.id = id;
    }

    public Player getPlayer() {
        return Bukkit.getPlayer(id);
    }

    @Override
    public Optional<CustomWorldData> getWorldData(UUID worldId) {
        return Optional.empty();
    }

    public void addStatistic(StatisticsKey key, BigNumber value) {
        statistics.merge(key, value, BigNumber::add);
    }

}
