package dev.matswuuu.simulator;

import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.reactivestreams.client.MongoClient;
import com.mongodb.reactivestreams.client.MongoClients;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.format.ConfigFormatRegistry;
import dev.matswuuu.config.provider.GitConfigProvider;
import dev.matswuuu.simulator.mongo.MongoConfig;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.reward.EventRewardService;
import dev.matswuuu.simulator.schedule.EventConfig;
import dev.matswuuu.simulator.schedule.EventSchedulerService;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.microservice.MicroServicePlatform;
import ru.cristalix.core.microservice.MicroserviceBootstrap;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.multiarena.MultiArenaService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmKind;
import ru.cristalix.core.realm.RealmService;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.transfer.TransferService;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class App {

    public static final String PROFILE = System.getenv("PROFILE");
    public static final String NAMESPACE = System.getenv("SIMULATOR_NAMESPACE");

    private ScheduledExecutorService executor;
    private CoreApi coreApi;
    private MongoClient mongoClient;
    private EventSchedulerService schedulerService;

    private ConfigSupplier<MongoConfig> mongoConfig;
    private ConfigSupplier<EventConfig> eventConfig;

    public void init() {
        this.executor = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());
        this.coreApi = CoreApi.get();

        loadConfigs();

        MicroServicePlatform platform = new MicroServicePlatform(1);
        MicroserviceBootstrap.bootstrap(platform);
        ISocketClient socketClient = coreApi.getSocketClient();
        EventBus<?> eventBus = coreApi.bus();

        IRealmService realmService = new RealmService(eventBus, socketClient);
        coreApi.registerService(IRealmService.class, realmService);
        realmService.getCurrentRealmInfo().setRealmKind(RealmKind.SERVICE);
        executor.scheduleAtFixedRate(realmService::fillRealmMap, 0, 5, TimeUnit.MINUTES);

        ITransferService transferService = new TransferService(socketClient);
        coreApi.registerService(ITransferService.class, transferService);
        IMultiArenaService multiArenaService = new MultiArenaService(socketClient);
        coreApi.registerService(IMultiArenaService.class, multiArenaService);

        MongoClientSettings settings = mongoConfig.get().getClientSettings();
        this.mongoClient = MongoClients.create(settings);
        MongoDatabase database = mongoClient.getDatabase(mongoConfig.get().getDatabase());

        QueueService queueService = new QueueService(socketClient, realmService, multiArenaService, transferService);
        queueService.init();
        EventRewardService rewardService = new EventRewardService(socketClient, database);

        this.schedulerService = new EventSchedulerService(socketClient, eventConfig);
        schedulerService.init();
    }

    public void destroy() {
        executor.shutdown();
        coreApi.stop();
        mongoClient.close();
        schedulerService.destroy();
    }

    private void loadConfigs() {
        ObjectMapper objectMapper = new JsonMapper();
        ConfigFormatRegistry formatRegistry = ConfigFormatRegistry.defaultRegistry();
        ConfigurationService configService = new ConfigurationService(objectMapper, formatRegistry);
        configService.registerProvider(
                GitConfigProvider.builder()
                        .formatRegistry(formatRegistry)
                        .username(System.getenv("CONFIG_GIT_USERNAME"))
                        .token(System.getenv("CONFIG_GIT_TOKEN"))
                        .gitUrl(System.getenv("CONFIG_GIT_URL"))
                        .branch(System.getenv("CONFIG_GIT_BRANCH"))
                        .build()
        );

        this.mongoConfig = configService.registerConfig(MongoConfig.class, "simulator.database.mongo");
        this.eventConfig = configService.registerConfig(EventConfig.class, "simulator.event");
        configService.setProfiles(PROFILE);
        configService.reload();
    }

}
