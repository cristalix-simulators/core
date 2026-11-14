package dev.matswuuu.simulator.base;

import com.mongodb.reactivestreams.client.MongoClient;
import com.mongodb.reactivestreams.client.MongoClients;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.format.ConfigFormatRegistry;
import dev.matswuuu.config.provider.GitConfigProvider;
import dev.matswuuu.simulator.mongo.MongoConfig;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.microservice.MicroServicePlatform;
import ru.cristalix.core.microservice.MicroserviceBootstrap;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmKind;
import ru.cristalix.core.realm.RealmService;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

@Slf4j
public abstract class BaseServiceApp {

    public static final String PROFILE = System.getenv("PROFILE");
    public static final String NAMESPACE = System.getenv("SIMULATOR_NAMESPACE");

    protected static final PathMatcher ROOT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:git/*/*");

    private ScheduledExecutorService executor;
    private CoreApi coreApi;
    private MongoClient mongoClient;

    public final void init() {
        this.executor = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());
        this.coreApi = CoreApi.get();

        MicroServicePlatform platform = new MicroServicePlatform(1);
        MicroserviceBootstrap.bootstrap(platform);

        initServices(new ServiceContext(executor, coreApi, coreApi.getSocketClient(), coreApi.bus()));
    }

    public final void destroy() {
        destroyServices();
        executor.shutdown();
        coreApi.stop();
        if (mongoClient != null) {
            mongoClient.close();
        }
    }

    protected ConfigurationService initConfigs(Consumer<ConfigurationService> registrar) {
        return initConfigs(registrar, ROOT_MATCHER::matches);
    }

    /**
     * Loads the configs a service consumes from the config repository.
     *
     * @param registrar registers the configs the service consumes
     * @param filter selects the repository files the service reads, on top of the repository root
     */
    protected ConfigurationService initConfigs(Consumer<ConfigurationService> registrar,
                                               Predicate<Path> filter) {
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
                        .filter(path -> !path.toFile().getName().startsWith(".") && filter.test(path))
                        .build()
        );

        registrar.accept(configService);
        configService.setProfiles(PROFILE);
        configService.reload();
        return configService;
    }

    protected ConfigSupplier<MongoConfig> registerMongoConfig(ConfigurationService configService) {
        return configService.registerConfig(MongoConfig.class, "simulator.database.mongo");
    }

    protected MongoClient initMongo(ConfigSupplier<MongoConfig> mongoConfig) {
        this.mongoClient = MongoClients.create(mongoConfig.get().getClientSettings());
        return mongoClient;
    }

    protected MongoDatabase initDatabase(MongoClient mongoClient, ConfigSupplier<MongoConfig> mongoConfig) {
        return mongoClient.getDatabase(mongoConfig.get().getDatabase());
    }

    protected IRealmService initRealmService(ServiceContext context) {
        IRealmService registered = context.getCoreApi().getService(IRealmService.class);
        if (registered != null) {
            return registered;
        }

        IRealmService realmService = new RealmService(context.getEventBus(), context.getSocketClient());
        context.getCoreApi().registerService(IRealmService.class, realmService);
        realmService.getCurrentRealmInfo().setRealmKind(RealmKind.SERVICE);
        context.getExecutor().scheduleAtFixedRate(() -> {
            try {
                realmService.fillRealmMap();
            } catch (Exception e) {
                log.error("Failed to fill realm map", e);
            }
        }, 0, 5, TimeUnit.MINUTES);
        return realmService;
    }

    public abstract void initServices(ServiceContext context);

    public void destroyServices() {
    }
}
