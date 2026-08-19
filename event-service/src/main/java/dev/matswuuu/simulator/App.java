package dev.matswuuu.simulator;

import dev.matswuuu.simulator.queue.QueueService;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.microservice.MicroServicePlatform;
import ru.cristalix.core.microservice.MicroserviceBootstrap;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.multiarena.MultiArenaService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmService;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.transfer.TransferService;

public class App {

    public static final String PROFILE = System.getenv("PROFILE");
    public static final String NAMESPACE = System.getenv("SIMULATOR_NAMESPACE");

    private CoreApi coreApi;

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
    }

    public void destroy() {
        coreApi.stop();
    }

}
