package dev.matswuuu.simulator.base;

import lombok.Getter;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.network.ISocketClient;

import java.util.concurrent.ScheduledExecutorService;

@Getter
public class ServiceContext {

    private final ScheduledExecutorService executor;
    private final CoreApi coreApi;
    private final ISocketClient socketClient;
    private final EventBus<?> eventBus;

    public ServiceContext(ScheduledExecutorService executor,
                          CoreApi coreApi,
                          ISocketClient socketClient,
                          EventBus<?> eventBus) {
        this.executor = executor;
        this.coreApi = coreApi;
        this.socketClient = socketClient;
        this.eventBus = eventBus;
    }

}
