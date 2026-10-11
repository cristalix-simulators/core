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
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.multiarena.MultiArenaService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmKind;
import ru.cristalix.core.realm.RealmService;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.transfer.TransferService;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class App extends BaseServiceApp {

    private ConfigSupplier<MongoConfig> mongoConfig;
    private ConfigSupplier<EventConfig> eventConfig;
    private EventSchedulerService schedulerService;

    @Override
    protected void initServices(ServiceContext context) {
        ScheduledExecutorService executor = context.getExecutor();
        CoreApi coreApi = context.getCoreApi();
        ISocketClient socketClient = context.getSocketClient();
        EventBus<?> eventBus = context.getEventBus();

        initConfigs(configService -> {
            this.mongoConfig = registerMongoConfig(configService);
            this.eventConfig = configService.registerConfig(EventConfig.class, "simulator.event");
        });

        IRealmService realmService = new RealmService(eventBus, socketClient);
        coreApi.registerService(IRealmService.class, realmService);
        realmService.getCurrentRealmInfo().setRealmKind(RealmKind.SERVICE);
        executor.scheduleAtFixedRate(realmService::fillRealmMap, 0, 5, TimeUnit.MINUTES);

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
    protected void destroyServices() {
        schedulerService.destroy();
    }
}
