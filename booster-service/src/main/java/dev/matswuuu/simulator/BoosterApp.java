package dev.matswuuu.simulator;

import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.booster.BoosterService;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.network.ISocketClient;

@Slf4j
public class BoosterApp extends BaseServiceApp {

    private BoosterService boosterService;

    @Override
    public void initServices(ServiceContext context) {
        ISocketClient socketClient = context.getSocketClient();

        initRealmService(context);

        this.boosterService = new BoosterService(
                IPermissionService.get(),
                socketClient,
                context.getExecutor()
        );
        boosterService.init();
    }

    @Override
    public void destroyServices() {
        boosterService.destroy();
    }

}
