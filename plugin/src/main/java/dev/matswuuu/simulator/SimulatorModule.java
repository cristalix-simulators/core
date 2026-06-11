package dev.matswuuu.simulator;

import dev.matswuuu.config.wada.world.LocationProvider;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.MessageServiceImpl;
import dev.matswuuu.simulator.config.ConfigModule;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import dev.matswuuu.simulator.leaderboard.command.LeaderboardCommand;
import dev.matswuuu.simulator.leaderboard.listener.PlayerJoinLeaderboardEventListener;
import dev.matswuuu.simulator.permission.PermissionListener;
import dev.matswuuu.simulator.permission.PermissionService;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.command.OpenInventoryCommand;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.listener.ModLoadedEventListener;
import dev.matswuuu.simulator.player.listener.PlayerDataLoadEventListener;
import dev.matswuuu.simulator.player.listener.PlayerJoinEventListener;
import dev.matswuuu.simulator.world.MultiMapLocationProvider;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.coupons.CouponsService;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.invoice.IInvoiceService;
import ru.cristalix.core.invoice.InvoiceService;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.tab.ITabService;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public abstract class SimulatorModule implements AppModule {

    protected final Plugin plugin;
    protected final ScheduledExecutorService executor;
    protected final ObjectMapper objectMapper;
    protected final ConfigModule configModule;

    protected MessageService messageService;
    protected PermissionService permissionService;
    protected DonateService donateService;
    protected SimulatorWorldService worldService;
    protected GameObjectService gameObjectService;
    protected LeaderboardService leaderboardService;

    protected InventoryMenu inventoryMenu;

    protected SimulatorPlayerFactory simulatorPlayerFactory;
    protected SimulatorPlayerInitializer<?> simulatorPlayerInitializer;

    public SimulatorModule(Plugin plugin,
                           ObjectMapper objectMapper,
                           ConfigModule configModule) {
        this.plugin = plugin;
        this.executor = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    protected abstract SimulatorPlayerFactory getPlayerFactory();

    protected abstract SimulatorPlayerInitializer<?> getPlayerInitializer();

    protected void registerEventListeners(PluginManager pluginManager) {
        pluginManager.registerEvents(new PlayerDataLoadEventListener(
                simulatorPlayerFactory, simulatorPlayerInitializer, objectMapper), plugin);
        pluginManager.registerEvents(new PlayerJoinEventListener(simulatorPlayerInitializer), plugin);
        pluginManager.registerEvents(new ModLoadedEventListener(simulatorPlayerInitializer), plugin);
        pluginManager.registerEvents(new PermissionListener(permissionService), plugin);
        pluginManager.registerEvents(new PlayerJoinLeaderboardEventListener(leaderboardService), plugin);
    }

    protected void registerMessageListeners(MessageService messageService) {

    }

    protected void registerCommands(IBukkitCommanderService commanderService) {
        commanderService.registerCommand(new LeaderboardCommand(leaderboardService));
        commanderService.registerCommand(new OpenInventoryCommand(inventoryMenu));
    }

    @Override
    public void init() {
        CoreApi coreApi = CoreApi.get();
        ISocketClient socketClient = coreApi.getSocketClient();

        IMapService mapService = new MapService();
        coreApi.registerService(IMapService.class, mapService);
        IInvoiceService invoiceService = new InvoiceService(socketClient);
        coreApi.registerService(IInvoiceService.class, invoiceService);
        ICouponsService couponsService = new CouponsService(socketClient);
        coreApi.registerService(ICouponsService.class, couponsService);

        IRealmService realmService = coreApi.getService(IRealmService.class);
        IPermissionService permissionService = coreApi.getService(IPermissionService.class);
        ITabService tabService = coreApi.getService(ITabService.class);
        IPlayerDataService playerDataService = coreApi.getService(IPlayerDataService.class);
        IBukkitCommanderService commanderService = coreApi.getService(IBukkitCommanderService.class);

        this.messageService = new MessageServiceImpl(plugin, objectMapper);

        this.worldService = new SimulatorWorldService(mapService, configModule.getWorldConfig());
        LocationProvider locationProvider = new MultiMapLocationProvider(worldService);
        configModule.getWadaConfigModule().init(locationProvider, Wada.get());

        this.permissionService = new PermissionService(configModule.getPermissionConfig());
        this.donateService = new DonateService(invoiceService, couponsService, configModule.getDonateConfig());
        this.leaderboardService = new LeaderboardService(permissionService, playerDataService, configModule.getLeaderboardConfig());
        executor.scheduleAtFixedRate(() -> leaderboardService.updateLeaderboards(false), 0, 1, TimeUnit.MINUTES);
        this.gameObjectService = new GameObjectService();

        this.inventoryMenu = new InventoryMenu(permissionService, tabService, messageService);

        this.simulatorPlayerFactory = getPlayerFactory();
        this.simulatorPlayerInitializer = getPlayerInitializer();

        new RealmInitializer(realmService, configModule.getRealmConfig());

        PluginManager pluginManager = plugin.getServer().getPluginManager();
        registerEventListeners(pluginManager);
        registerMessageListeners(messageService);
        registerCommands(commanderService);
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }

}
