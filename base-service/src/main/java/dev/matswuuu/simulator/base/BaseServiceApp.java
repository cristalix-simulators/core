package dev.matswuuu.simulator.base;

import com.mongodb.reactivestreams.client.MongoClient;
import com.mongodb.reactivestreams.client.MongoClients;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.format.ConfigFormatRegistry;
import dev.matswuuu.config.provider.GitConfigProvider;
import dev.matswuuu.simulator.mongo.MongoConfig;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.microservice.MicroServicePlatform;
import ru.cristalix.core.microservice.MicroserviceBootstrap;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

public abstract class BaseServiceApp {

    public static final String PROFILE = System.getenv("PROFILE");
    public static final String NAMESPACE = System.getenv("SIMULATOR_NAMESPACE");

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
                        .filter(path -> !path.toFile().getName().startsWith("."))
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

    public abstract void initServices(ServiceContext context);

    public void destroyServices() {
    }
}
