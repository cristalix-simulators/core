package dev.matswuuu.simulator.event.player;

import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.GamePlayer;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.world.CustomWorldData;
import dev.matswuuu.simulator.world.CustomWorldHolder;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

@Data
public abstract class EventPlayer implements GamePlayer {

    private final UUID id;
    private final SequencedMap<StatisticsKey, BigNumber> statistics = new LinkedHashMap<>();
    private EventPlayerMetadata metadata;
    private int gamePoints;
    private boolean alive = true;

    private boolean modsLoaded;

    public EventPlayer(UUID id) {
        this.id = id;
    }

    @Override
    public UUID getId() {
        return id;
    }

    protected void registerStatistics(StatisticsKey key) {
        statistics.put(key, BigNumber.ZERO);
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
