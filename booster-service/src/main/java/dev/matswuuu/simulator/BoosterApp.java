package dev.matswuuu.simulator;

import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.booster.BoosterService;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmKind;
import ru.cristalix.core.realm.RealmService;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class BoosterApp extends BaseServiceApp {

    private BoosterService boosterService;

    @Override
    public void initServices(ServiceContext context) {
        ScheduledExecutorService executor = context.getExecutor();
        CoreApi coreApi = context.getCoreApi();
        ISocketClient socketClient = context.getSocketClient();
        EventBus<?> eventBus = context.getEventBus();

        IRealmService realmService = new RealmService(eventBus, socketClient);
        coreApi.registerService(IRealmService.class, realmService);
        realmService.getCurrentRealmInfo().setRealmKind(RealmKind.SERVICE);
        executor.scheduleAtFixedRate(() -> {
            try {
                realmService.fillRealmMap();
            } catch (Exception e) {
                log.error("Failed to fill realm map", e);
            }
        }, 0, 5, TimeUnit.MINUTES);

        this.boosterService = new BoosterService(
                IPermissionService.get(),
                socketClient,
                executor
        );
        boosterService.init();
    }

    @Override
    public void destroyServices() {
        boosterService.destroy();
    }

}
