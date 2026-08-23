package dev.matswuuu.simulator.event.player;

import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.stat.StatHolder;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.world.CustomWorldData;
import dev.matswuuu.simulator.world.CustomWorldHolder;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

@Data
public abstract class EventPlayer implements CustomWorldHolder, VisualViewer {

    private final UUID id;
    private final SequencedMap<StatisticsKey, BigNumber> statistics = new LinkedHashMap<>();
    private EventPlayerMetadata metadata;
    private int points;
    private boolean alive = true;

    private boolean modsLoaded;

    public EventPlayer(UUID id) {
        this.id = id;
    }

    protected void registerStatistics(StatisticsKey key) {
        statistics.put(key, BigNumber.ZERO);
    }

    public Player getPlayer() {
        return Bukkit.getPlayer(id);
    }

    @Override
    public Optional<CustomWorldData> getWorldData(UUID worldId) {
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    public <T extends EventPlayerMetadata> T getMetadata() {
        return (T) metadata;
    }

    public void addStatistic(StatisticsKey key, BigNumber value) {
        statistics.merge(key, value, BigNumber::add);
    }

    public void addStatistic(StatisticsKey key, double value) {
        addStatistic(key, new BigNumber(value));
    }

}
