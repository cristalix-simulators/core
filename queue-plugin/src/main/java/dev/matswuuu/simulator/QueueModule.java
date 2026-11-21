package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.QueueConfigModule;
import dev.matswuuu.simulator.config.command.ReloadConfigCommand;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import dev.matswuuu.simulator.permission.PermissionListener;
import dev.matswuuu.simulator.permission.PermissionService;
import dev.matswuuu.simulator.queue.QueueService;
import dev.matswuuu.simulator.queue.QueueTitleService;
import dev.matswuuu.simulator.queue.command.BlockQueueCommand;
import dev.matswuuu.simulator.queue.command.RestartCommand;
import dev.matswuuu.simulator.queue.command.TransferCommand;
import dev.matswuuu.simulator.initializer.WorldInitializer;
import dev.matswuuu.simulator.queue.listener.CancellableQueueListener;
import dev.matswuuu.simulator.queue.listener.PlayerListener;
import dev.matswuuu.simulator.restart.RestartService;
import dev.matswuuu.simulator.whitelist.WhitelistService;
import dev.matswuuu.simulator.whitelist.listener.WhitelistListener;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.tab.ITabService;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.transfer.TransferService;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

public class QueueModule extends AbstractModule<QueueConfigModule> {

    private static final int TICK_PERIOD_SECONDS = 3;
    private static final int RESTART_TICK_PERIOD_SECONDS = 1;

    private PermissionService permissionService;
    private WhitelistService whitelistService;
    private QueueService queueService;
    private QueueTitleService titleService;
    private RestartService restartService;

    public QueueModule(Plugin plugin,
                       ObjectMapper objectMapper,
                       QueueConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    public void preInit() {
        CoreApi coreApi = CoreApi.get();
        ISocketClient socketClient = coreApi.getSocketClient();

        ITransferService transferService = new TransferService(socketClient);
        coreApi.registerService(ITransferService.class, transferService);

        this.permissionService = new PermissionService(IPermissionService.get(), configModule.getPermissionConfig());
        this.whitelistService = new WhitelistService(configModule.getWhitelistConfig(), IPermissionService.get());

        new WorldInitializer();

        IRealmService realmService = IRealmService.get();
        this.queueService = new QueueService(realmService, transferService, configModule.getQueueConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, queueService::tick, 0, TICK_PERIOD_SECONDS * 20);

        this.titleService = new QueueTitleService(configModule.getQueueConfig());

        this.restartService = new RestartService(CoreApi.get().getSocketClient(), realmService);
        restartService.init();
        Bukkit.getScheduler().runTaskTimer(plugin, restartService::tick, 0, RESTART_TICK_PERIOD_SECONDS * 20);
    }

    @Override
    public void postInit() {

    }

    @Override
    protected void registerEventListeners() {
        CoreApi coreApi = CoreApi.get();
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        pluginManager.registerEvents(new PlayerListener(plugin, queueService, titleService, IPermissionService.get()), plugin);
        pluginManager.registerEvents(new CancellableQueueListener(), plugin);
        pluginManager.registerEvents(new PermissionListener(permissionService, plugin, ITabService.get()), plugin);
        pluginManager.registerEvents(new WhitelistListener(whitelistService, IPermissionService.get(), coreApi.bus()), plugin);
    }

    @Override
    protected void registerCommands() {
        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);
        commanderService.registerCommand(new ReloadConfigCommand(executor, configModule.getConfigService()));
        commanderService.registerCommand(new TransferCommand());
        commanderService.registerCommand(new BlockQueueCommand(queueService));
        commanderService.registerCommand(new RestartCommand(restartService, titleService));
    }

    @Override
    public void init() {
        IRealmService realmService = IRealmService.get();
        new RealmInitializer(realmService, configModule.getRealmConfig());
        realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
        super.init();
        // QueueService.init() calls realmService.forceUpdate(), the only push of this realm's info
        // anywhere in the codebase, so it has to stay after the RealmInitializer above - otherwise
        // the backend would keep the unconfigured realm. super.init() creates queueService.
        queueService.init();
    }

}
