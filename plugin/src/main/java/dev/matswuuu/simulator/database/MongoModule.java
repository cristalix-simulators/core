package dev.matswuuu.simulator.database;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.mongo.MongoConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.data.PlayerDataService;
import ru.cristalix.core.data.listener.PlayerChangeConnectionStateListener;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
public class MongoModule implements AppModule {

    private final Plugin plugin;
    private final ObjectMapper objectMapper;
    private final MongoConfig mongoConfig;

    private MongoDatabase c7xDatabase;

    public MongoModule(Plugin plugin,
                       ObjectMapper objectMapper,
                       ConfigSupplier<MongoConfig> mongoConfig) {
        this.plugin = plugin;
        this.objectMapper = objectMapper;
        this.mongoConfig = mongoConfig.get();
    }

    private String serialize(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return null;
        }

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorPlayerDocument<?> document = simulatorPlayer.toDocument();
        return objectMapper.writerFor(document.getClass()).writeValueAsString(document);
    }

    public MongoDatabase getC7xDatabase() {
        return c7xDatabase;
    }

    public com.mongodb.reactivestreams.client.MongoDatabase getDatabase() {
        return getC7xDatabase().getDatabase();
    }

    @Override
    public void init() {
        this.c7xDatabase = new MongoDatabase();
        try {
            c7xDatabase
                    .connect(mongoConfig.getConnectionString())
                    .orTimeout(10, TimeUnit.SECONDS)
                    .join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof TimeoutException) {
                log.error("MongoDB connection timed out", e);
            } else {
                log.error("MongoDB connection failed", e);
            }
        }

        String playerCollection = mongoConfig.getPlayerCollection();
        PlayerDataService playerDataService = new PlayerDataService(c7xDatabase, playerCollection);
        playerDataService.setCacheUpdateHandler(playerId -> {
            String json = serialize(playerId);
            return json == null ? null : c7xDatabase.createDocument().fromJson(json);
        });
        CoreApi.get().registerService(IPlayerDataService.class, playerDataService);

        PlayerChangeConnectionStateListener stateListener = new PlayerChangeConnectionStateListener(playerDataService);
        Bukkit.getPluginManager().registerEvents(stateListener, plugin);
    }

}
