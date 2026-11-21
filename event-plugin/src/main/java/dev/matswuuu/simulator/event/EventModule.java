package dev.matswuuu.simulator.event;

import dev.matswuuu.simulator.AbstractModule;
import dev.matswuuu.simulator.config.command.ReloadConfigCommand;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.arena.EventArenaService;
import dev.matswuuu.simulator.config.BaseConfigModule;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import dev.matswuuu.simulator.event.notification.EventNotificationService;
import dev.matswuuu.simulator.event.player.GlobalPlayerInitializer;
import dev.matswuuu.simulator.event.player.listener.GlobalPlayerJoinEventListener;
import dev.matswuuu.simulator.permission.PermissionListener;
import dev.matswuuu.simulator.permission.PermissionService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.cdncache.CdnCacheService;
import ru.cristalix.core.cdncache.ICdnCacheService;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapService;
import ru.cristalix.core.multiarena.IArenaController;
import ru.cristalix.core.multiarena.IMultiArenaService;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.tab.ITabService;
import tools.jackson.databind.ObjectMapper;

public abstract class EventModule<T extends BaseConfigModule> extends AbstractModule<T> {

    protected PermissionService permissionService;
    protected EventArenaService eventService;
    protected ResourcePackService resourcePackService;

    protected GlobalPlayerInitializer playerInitializer;

    public EventModule(Plugin plugin,
                       ObjectMapper objectMapper,
                       T configModule) {
        super(plugin, objectMapper, configModule);
    }

    public abstract GlobalPlayerInitializer getGlobalPlayerInitializer();

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        pluginManager.registerEvents(new PermissionListener(permissionService, plugin, ITabService.get()), plugin);
        pluginManager.registerEvents(new GlobalPlayerJoinEventListener(playerInitializer), plugin);
    }

    @Override
    protected void registerCommands() {
        super.registerCommands();
        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);
        commanderService.registerCommand(new ReloadConfigCommand(executor, configModule.getConfigService()));
    }

    @Override
    public void preInit() {
        CoreApi coreApi = CoreApi.get();
        IMapService mapService = new MapService();
        coreApi.registerService(IMapService.class, mapService);
        ICdnCacheService cdnCacheService = new CdnCacheService(coreApi.getSocketClient());
        coreApi.registerService(ICdnCacheService.class, cdnCacheService);

        IMultiArenaService multiArenaService = coreApi.getService(IMultiArenaService.class);
        IArenaController<EventArena<?>> arenaController = multiArenaService.getArenaController();

        this.permissionService = new PermissionService(IPermissionService.get(), configModule.getPermissionConfig());
        this.eventService = new EventArenaService(arenaController);
        this.resourcePackService = new ResourcePackService(executor, cdnCacheService, configModule.getResourcePackConfig());
        new EventNotificationService();
    }

    @Override
    public void postInit() {
        this.playerInitializer = getGlobalPlayerInitializer();
    }

    @Override
    public void init() {
        IRealmService realmService = IRealmService.get();
        new RealmInitializer(realmService, configModule.getRealmConfig());
        super.init();
        realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
    }

}
