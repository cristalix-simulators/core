package dev.matswuuu.simulator;

import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class App extends BaseServiceApp {

    private final EventApp eventApp = new EventApp();
    private final BoosterApp boosterApp = new BoosterApp();
    private final BotApp botApp = new BotApp();

    @Override
    public void initServices(ServiceContext context) {
        eventApp.initServices(context);
        boosterApp.initServices(context);
        botApp.initServices(context);
    }

    @Override
    public void destroyServices() {
        botApp.destroyServices();
        boosterApp.destroyServices();
        eventApp.destroyServices();
    }
}
