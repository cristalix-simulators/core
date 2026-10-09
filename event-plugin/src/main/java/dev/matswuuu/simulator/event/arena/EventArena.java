package dev.matswuuu.simulator.event.arena;

import com.google.gson.JsonObject;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.event.EventArenaMetadata;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import ru.cristalix.core.multiarena.Arena;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class EventArena<M extends EventArenaMetadata> extends Arena {

    private final Set<AppModule> modules = new HashSet<>();
    @Getter
    protected final EventPlugin plugin;
    protected final ObjectMapper objectMapper;

    @Getter
    protected final M eventMetadata;
    @Getter
    protected final long startTime = System.currentTimeMillis();

    @Setter
    @Getter
    private GameState gameState = GameState.WAITING;
    @Setter
    private Location spawnLocation;

    public EventArena(EventPlugin plugin,
                      ArenaData data,
                      ObjectMapper objectMapper) {
        super(plugin, data);
        this.plugin = plugin;
        this.objectMapper = objectMapper;

        JsonObject settings = getData().getInfo().getSettings();
        this.eventMetadata = objectMapper.readValue(settings.toString(), getMetadataClass());
    }

    @SuppressWarnings("unchecked")
    private Class<M> getMetadataClass() {
        Type superType = getClass().getGenericSuperclass();
        if (superType instanceof ParameterizedType parameterized) {
            return (Class<M>) parameterized.getActualTypeArguments()[0];
        }

        throw new IllegalStateException("Can not determine metadata class");
    }

    public abstract void init();

    public <T extends AppModule> T registerModule(T module) {
        modules.add(module);
        module.init();
        return module;
    }

    @Override
    public Location getSpawnLocation() {
        return spawnLocation;
    }

    @SuppressWarnings("unchecked")
    public <T extends EventPlayer> Set<T> getEventPlayers() {
        return getPlayers().stream()
                .map(Player::getBungeePlayer)
                .filter(EventPlayer.class::isInstance)
                .map(eventPlayer -> (T) eventPlayer)
                .collect(Collectors.toSet());
    }

    @Override
    public final void initialize() {
        init();
    }

    @Override
    protected final void onClose() {
        super.onClose();
        for (AppModule module : modules) {
            module.destroy();
        }
    }

}
