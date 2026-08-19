package dev.matswuuu.simulator;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.format.ConfigFormatRegistry;
import dev.matswuuu.config.provider.GitConfigProvider;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.schedule.EventConfig;
import dev.matswuuu.simulator.schedule.EventSchedulerService;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.microservice.MicroServicePlatform;
import ru.cristalix.core.microservice.MicroserviceBootstrap;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.multiarena.MultiArenaService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.transfer.TransferService;
import tools.jackson.databind.ObjectMapper;

public class App {

    public static final String PROFILE = System.getenv("PROFILE");
    public static final String NAMESPACE = System.getenv("SIMULATOR_NAMESPACE");

    private CoreApi coreApi;
    private EventSchedulerService schedulerService;

    public void init() {
        this.coreApi = CoreApi.get();

        MicroServicePlatform platform = new MicroServicePlatform(1);
        MicroserviceBootstrap.bootstrap(platform);
        ISocketClient socketClient = coreApi.getSocketClient();

        TransferService transferService = new TransferService(socketClient);
        coreApi.registerService(ITransferService.class, transferService);
        MultiArenaService multiArenaService = new MultiArenaService(socketClient);
        coreApi.registerService(IMultiArenaService.class, multiArenaService);

        QueueService queueService = new QueueService(socketClient, multiArenaService, transferService);
        queueService.init();

        ConfigSupplier<EventConfig> scheduleConfig = loadScheduleConfig();
        this.schedulerService = new EventSchedulerService(socketClient, scheduleConfig);
        schedulerService.init();
    }

    public void destroy() {
        if (schedulerService != null) {
            schedulerService.destroy();
        }
        coreApi.stop();
    }

    private ConfigSupplier<EventConfig> loadScheduleConfig() {
        ObjectMapper objectMapper = new ObjectMapper();
        ConfigFormatRegistry formatRegistry = ConfigFormatRegistry.defaultRegistry();
        ConfigurationService configService = new ConfigurationService(objectMapper, formatRegistry);
        configService.registerProvider(
                GitConfigProvider.builder()
                        .formatRegistry(formatRegistry)
                        .username(System.getenv("CONFIG_GIT_USERNAME"))
                        .token(System.getenv("CONFIG_GIT_TOKEN"))
                        .gitUrl(System.getenv("CONFIG_GIT_URL"))
                        .branch(System.getenv("CONFIG_GIT_BRANCH"))
                        .filter(path -> path.toString().contains("event-schedule"))
                        .build()
        );

        ConfigSupplier<EventConfig> config = configService.registerConfig(EventConfig.class, "simulator.event");
        configService.setProfiles(PROFILE);
        configService.reload();
        return config;
    }

}
