package dev.matswuuu.simulator.event;

import dev.matswuuu.config.wada.world.LocationProvider;
import dev.matswuuu.simulator.AbstractModule;
import dev.matswuuu.simulator.event.booster.BoosterService;
import dev.matswuuu.simulator.event.booster.handler.EffectBoosterHandler;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleService;
import dev.matswuuu.simulator.event.player.PlayerService;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.message.ArenaMessageService;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.player.listener.ModLoadedEventListener;
import dev.matswuuu.simulator.event.player.listener.PlayerJoinEventListener;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.*;
import dev.matswuuu.wada.WadaAddons;
import gg.cristalix.wada.Wada;
import org.bukkit.block.Block;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.InventoryHolder;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.event.EventContext;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.transfer.ITransferService;
import tools.jackson.databind.ObjectMapper;

public abstract class ArenaModule<
        T extends ArenaConfigModule,
        A extends EventArena<?>> extends AbstractModule<T> {

    protected final A arena;
    protected ArenaMessageService messageService;
    protected EventWorldService worldService;
    protected ResourcePackService resourcePackService;
    protected EventLifecycleService lifecycleService;
    protected PlayerService playerService;
    protected GameObjectService gameObjectService;
    protected VisualObjectService visualObjectService;
    protected BoosterService boosterService;

    protected EventPlayerInitializer<?> playerInitializer;

    public ArenaModule(A arena,
                       ObjectMapper objectMapper,
                       T configModule) {
        super(arena.getPlugin(), objectMapper, configModule);
        this.arena = arena;
    }

    protected abstract EventPlayerInitializer<?> getPlayerInitializer();

    @Override
    protected void registerBeans() {
        super.registerBeans();
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.cancel(FoodLevelChangeEvent.class);
        context.filter(PlayerInteractEvent.class, event -> {
            Block block = event.getClickedBlock();
            return event.getAction() != Action.RIGHT_CLICK_BLOCK
                    || !(block.getState() instanceof InventoryHolder);
        });
        context.subscribe(new PlayerJoinEventListener(arena.getEventMetadata(), playerInitializer));
        context.subscribe(new ModLoadedEventListener(playerInitializer));
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();
    }

    @Override
    protected void registerCommands() {
        super.registerCommands();
    }

    @Override
    public void preInit() {
        CoreApi coreApi = CoreApi.get();
        ISocketClient socketClient = coreApi.getSocketClient();
        ITransferService transferService = coreApi.getService(ITransferService.class);

        this.messageService = new ArenaMessageService(arena, plugin, objectMapper);
        this.worldService = new EventWorldService(arena, new WorldLoader(IMapService.get()), configModule.getWorldConfig());
        this.resourcePackService = new ResourcePackService(executor, configModule.getResourcePackConfig());
        this.lifecycleService = new EventLifecycleService(socketClient, transferService, arena, configModule.getLifecycleConfig());
        arena.getContext().after(20 * 5, _ -> lifecycleService.prepare());
        this.playerService = new PlayerService(worldService, arena, configModule.getPlayerConfig());
        arena.getContext().every(20, _ -> {
            playerService.updateAlivePlayers();
            playerService.updateTop();
        });
        this.gameObjectService = new GameObjectService();
        this.visualObjectService = new VisualObjectService(messageService);
        this.boosterService = new BoosterService(arena, worldService, configModule.getBoosterConfig());
        boosterService.registerHandler(new EffectBoosterHandler());

        LocationProvider locationProvider = properties -> worldService.requireLocation(properties.getLocation());
        configModule.getWadaConfigModule().init(locationProvider, Wada.get());
        if (WadaAddons.get() != null) {
            configModule.getWadaAddonsConfigModule().init(WadaAddons.get());
        }

        this.playerInitializer = getPlayerInitializer();
    }

    @Override
    public void postInit() {

    }

}
