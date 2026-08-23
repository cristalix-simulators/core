package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.QueueConfigModule;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmStatus;
import tools.jackson.databind.ObjectMapper;

public class QueueModule extends AbstractModule<QueueConfigModule> {

    public QueueModule(Plugin plugin,
                       ObjectMapper objectMapper,
                       QueueConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    public void preInit() {

    }

    @Override
    public void postInit() {

    }

    @Override
    public void init() {
        IRealmService realmService = IRealmService.get();
        new RealmInitializer(realmService, configModule.getRealmConfig());
        super.init();
        realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
    }

}
