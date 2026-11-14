package dev.matswuuu.simulator;

import com.mongodb.reactivestreams.client.MongoClient;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.mongo.MongoConfig;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.reward.EventRewardService;
import dev.matswuuu.simulator.schedule.EventConfig;
import dev.matswuuu.simulator.schedule.EventSchedulerService;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.multiarena.MultiArenaService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.transfer.TransferService;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Predicate;

@Slf4j
public class EventApp extends BaseServiceApp {

    private ConfigSupplier<MongoConfig> mongoConfig;
    private ConfigSupplier<EventConfig> eventConfig;
    private EventSchedulerService schedulerService;

    @Override
    public void initServices(ServiceContext context) {
        CoreApi coreApi = context.getCoreApi();
        ISocketClient socketClient = context.getSocketClient();

        initConfigs(configService -> {
            this.mongoConfig = registerMongoConfig(configService);
            this.eventConfig = configService.registerConfig(EventConfig.class, "simulator.event");
        }, configFilter(requireConfigDir(System.getenv("CONFIG_DIR"))));

        IRealmService realmService = initRealmService(context);

        ITransferService transferService = new TransferService(socketClient);
        coreApi.registerService(ITransferService.class, transferService);
        IMultiArenaService multiArenaService = new MultiArenaService(socketClient);
        coreApi.registerService(IMultiArenaService.class, multiArenaService);

        MongoClient mongoClient = initMongo(mongoConfig);
        MongoDatabase database = initDatabase(mongoClient, mongoConfig);

        QueueService queueService = new QueueService(socketClient, realmService, multiArenaService, transferService);
        queueService.init();
        new EventRewardService(socketClient, database);

        this.schedulerService = new EventSchedulerService(socketClient, eventConfig);
        schedulerService.init();
    }

    @Override
    public void destroyServices() {
        schedulerService.destroy();
    }

    /**
     * Selects the config repository files this service reads: the repository root files and the
     * simulator's own config directory. The event schedule lives in {@code <config-dir>/event.yml},
     * which the repository root alone does not reach.
     *
     * @param configDir the simulator's config directory name in the config repository
     */
    static Predicate<Path> configFilter(String configDir) {
        PathMatcher configDirMatcher = FileSystems.getDefault()
                .getPathMatcher("glob:git/*/%s/**".formatted(configDir));
        return path -> ROOT_MATCHER.matches(path) || configDirMatcher.matches(path);
    }

    /**
     * @param configDir the value of the {@code CONFIG_DIR} environment variable
     * @return the simulator's config directory name in the config repository
     * @throws IllegalStateException when the environment does not name it
     */
    static String requireConfigDir(String configDir) {
        if (configDir == null || configDir.isBlank()) {
            throw new IllegalStateException(
                    "Environment variable %s is required: it names the simulator config directory in the config repository"
                            .formatted(CONFIG_DIR_VARIABLE));
        }
        return configDir.trim();
    }
}
