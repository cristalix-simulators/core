package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.QueueConfigModule;
import dev.matswuuu.simulator.config.command.ReloadConfigCommand;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.queue.command.BlockQueueCommand;
import dev.matswuuu.simulator.queue.command.RestartCancelCommand;
import dev.matswuuu.simulator.queue.command.RestartScheduleCommand;
import dev.matswuuu.simulator.queue.command.TransferCommand;
import dev.matswuuu.simulator.queue.initializer.WorldInitializer;
import dev.matswuuu.simulator.queue.listener.CancellableQueueListener;
import dev.matswuuu.simulator.queue.listener.PlayerListener;
import dev.matswuuu.simulator.queue.restart.RestartService;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.transfer.ITransferService;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

public class QueueModule extends AbstractModule<QueueConfigModule> {

    private static final int TICK_PERIOD_SECONDS = 3;
    private static final int RESTART_TICK_PERIOD_SECONDS = 1;

    private IRealmService realmService;
    private QueueService queueService;
    private RestartService restartService;

    public QueueModule(Plugin plugin,
                       ObjectMapper objectMapper,
                       QueueConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    public void preInit() {
        new WorldInitializer();

        this.realmService = IRealmService.get();
        this.queueService = new QueueService(realmService, ITransferService.get(), configModule.getQueueConfig());
        executor.scheduleAtFixedRate(queueService::tick,
                TICK_PERIOD_SECONDS, TICK_PERIOD_SECONDS, TimeUnit.SECONDS);

        this.restartService = new RestartService(CoreApi.get().getSocketClient(), realmService);
        restartService.init();
        executor.scheduleAtFixedRate(restartService::tick,
                RESTART_TICK_PERIOD_SECONDS, RESTART_TICK_PERIOD_SECONDS, TimeUnit.SECONDS);
    }

    @Override
    public void postInit() {

    }

    @Override
    protected void registerEventListeners() {
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        pluginManager.registerEvents(new PlayerListener(plugin, queueService), plugin);
        pluginManager.registerEvents(new CancellableQueueListener(), plugin);
    }

    @Override
    protected void registerCommands() {
        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);
        commanderService.registerCommand(new ReloadConfigCommand(configModule.getConfigService()));
        commanderService.registerCommand(new TransferCommand());
        commanderService.registerCommand(new BlockQueueCommand(queueService));
        commanderService.registerCommand(new RestartScheduleCommand(restartService));
        commanderService.registerCommand(new RestartCancelCommand(restartService));
    }

    @Override
    public void init() {
        new RealmInitializer(realmService, configModule.getRealmConfig());
        super.init();
        realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
        queueService.init();
    }

}
