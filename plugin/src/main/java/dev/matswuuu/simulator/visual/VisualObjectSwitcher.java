package dev.matswuuu.simulator.visual;

import dev.matswuuu.config.ConfigSupplier;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
public class VisualObjectSwitcher {

    private static final long TICK_PERIOD = 20;

    private final VisualObjectService visualObjectService;
    private final ConfigSupplier<VisualObjectConfig> visualObjectConfig;
    private final Map<VisualObjectGroup, GroupState> states = new HashMap<>();

    public VisualObjectSwitcher(VisualObjectService visualObjectService,
                                Plugin plugin,
                                ConfigSupplier<VisualObjectConfig> visualObjectConfig) {
        this.visualObjectService = visualObjectService;
        this.visualObjectConfig = visualObjectConfig;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, TICK_PERIOD, TICK_PERIOD);
    }

    private void tick() {
        VisualObjectConfig config = visualObjectConfig.get();
        if (config == null || config.getGroups() == null) return;

        long now = System.currentTimeMillis();
        for (VisualObjectGroup group : config.getGroups()) {
            GroupState state = states.computeIfAbsent(group, key -> new GroupState());
            if (!state.initialized) {
                if (!applyInitial(group)) continue;
                state.initialized = true;
                state.cursor = 0;
                state.lastSwitchAt = now;
                continue;
            }
            if (now - state.lastSwitchAt < group.getChangeInterval().toMillis()) continue;

            switchNext(group, state.cursor);
            state.cursor = (state.cursor + 1) % group.getObjectKeys().size();
            state.lastSwitchAt = now;
        }
    }

    private boolean applyInitial(VisualObjectGroup group) {
        List<VisualObject> objects = resolve(group);
        if (objects == null || objects.size() < 2) return false;

        for (int i = 0; i < objects.size(); i++) {
            setVisible(objects.get(i), i == 0);
        }
        return true;
    }

    private void switchNext(VisualObjectGroup group, int fromIndex) {
        List<VisualObject> objects = resolve(group);
        if (objects == null || fromIndex >= objects.size()) return;

        int toIndex = objects.size() < 2 ? fromIndex : (fromIndex + 1) % objects.size();
        setVisible(objects.get(fromIndex), false);
        setVisible(objects.get(toIndex), true);
    }

    private List<VisualObject> resolve(VisualObjectGroup group) {
        if (group.getObjectKeys() == null || group.getObjectKeys().isEmpty()) return null;

        List<VisualObject> objects = new ArrayList<>();
        for (String objectKey : group.getObjectKeys()) {
            VisualObject visualObject = visualObjectService.getVisualObject(objectKey).orElse(null);
            if (visualObject == null) {
                log.warn("Visual object '{}' not found for switching", objectKey);
                return null;
            }
            if (!objects.contains(visualObject)) {
                objects.add(visualObject);
            }
        }
        return objects;
    }

    private void setVisible(VisualObject visualObject, boolean visible) {
        visualObject.setHidden(!visible);

        if (visible) {
            if (!(visualObject instanceof WorldVisualObject worldObject)) return;
            visualObjectService.addViewers(worldObject.getChunkViewers(), visualObject);
            return;
        }

        Set<VisualViewer> viewers = visualObject.getViewers().stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .map(Player::<VisualViewer>getBungeePlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        visualObjectService.removeViewers(viewers, visualObject);
    }

    private static class GroupState {

        private boolean initialized;
        private int cursor;
        private long lastSwitchAt;

    }

}
