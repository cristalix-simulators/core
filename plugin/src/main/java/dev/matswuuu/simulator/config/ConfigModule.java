package dev.matswuuu.simulator.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.config.format.ConfigFormatRegistry;
import dev.matswuuu.config.provider.ClasspathConfigProvider;
import dev.matswuuu.config.provider.GitConfigProvider;
import dev.matswuuu.config.wada.WadaConfigModule;
import dev.matswuuu.config.wada.addons.WadaAddonsConfigModule;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.game.aura.config.AuraConfig;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.core.realm.RealmConfig;
import dev.matswuuu.simulator.database.MongoConfig;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.event.config.EventConfig;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.leaderboard.LeaderboardConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.permission.PermissionConfig;
import dev.matswuuu.simulator.player.config.PlayerConfig;
import dev.matswuuu.simulator.player.inventory.InventoryConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.resourcepack.ResourcePackConfig;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.upgradetree.config.UpgradeTreeConfig;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayConfig;
import dev.matswuuu.simulator.world.config.WorldConfig;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

public abstract class ConfigModule implements AppModule {

    private final ObjectMapper objectMapper;
    private final String username;
    private final String token;
    private final String gitUrl;
    private final String branch;

    @Getter
    private ConfigurationService configService;

    @Getter
    private ConfigSupplier<RealmConfig> realmConfig;

    @Getter
    private ConfigSupplier<MongoConfig> mongoConfig;
    @Getter
    private ConfigSupplier<PermissionConfig> permissionConfig;
    @Getter
    private ConfigSupplier<PlayerConfig> playerConfig;
    @Getter
    private ConfigSupplier<DonateConfig> donateConfig;
    @Getter
    private ConfigSupplier<LeaderboardConfig> leaderboardConfig;
    @Getter
    private ConfigSupplier<WorldConfig> worldConfig;
    @Getter
    private ConfigSupplier<ResourcePackConfig> resourcePackConfig;
    @Getter
    private ConfigSupplier<InventoryConfig> inventoryConfig;
    @Getter
    private ConfigSupplier<LootBoxConfig> lootBoxConfig;
    @Getter
    private ConfigSupplier<StatConfig> statConfig;
    @Getter
    private ConfigSupplier<GameResourceConfig> gameResourceConfig;
    @Getter
    private ConfigSupplier<AuraConfig> auraConfig;
    @Getter
    private ConfigSupplier<PetConfig> petConfig;
    @Getter
    private ConfigSupplier<RebirthConfig> rebirthConfig;
    @Getter
    private ConfigSupplier<AwakeningConfig> awakeningConfig;
    @Getter
    private ConfigSupplier<EventConfig> eventConfig;
    @Getter
    private ConfigSupplier<WorldDisplayConfig> worldDisplayConfig;
    @Getter
    private ConfigSupplier<UpgradeTreeConfig> upgradeTreeConfig;

    @Getter
    private WadaConfigModule wadaConfigModule;
    @Getter
    private WadaAddonsConfigModule wadaAddonsConfigModule;

    public ConfigModule(ObjectMapper objectMapper,
                        String username,
                        String token,
                        String gitUrl,
                        String branch) {
        this.objectMapper = objectMapper;
        this.username = username;
        this.token = token;
        this.gitUrl = gitUrl;
        this.branch = branch;
    }

    public ConfigModule(ObjectMapper objectMapper) {
        this(
                objectMapper,
                System.getenv("CONFIG_GIT_USERNAME"),
                System.getenv("CONFIG_GIT_TOKEN"),
                System.getenv("CONFIG_GIT_URL"),
                System.getenv("CONFIG_GIT_BRANCH")
        );
    }

    protected void registerConfigs(ConfigurationService service) {
        this.realmConfig = service.registerConfig(RealmConfig.class, "core.realm");

        this.wadaConfigModule = new WadaConfigModule();
        wadaConfigModule.register(service);
        this.wadaAddonsConfigModule = new WadaAddonsConfigModule();
        wadaAddonsConfigModule.register(service);

        this.mongoConfig = service.registerConfig(MongoConfig.class, "simulator.database.mongo");
        this.permissionConfig = service.registerConfig(PermissionConfig.class, "simulator.permission");
        this.playerConfig = service.registerConfig(PlayerConfig.class, "simulator.player");
        this.donateConfig = service.registerConfig(DonateConfig.class, "simulator.donate");
        this.leaderboardConfig = service.registerConfig(LeaderboardConfig.class, "simulator.leaderboard");
        this.worldConfig = service.registerConfig(WorldConfig.class, "simulator.world");
        this.inventoryConfig = service.registerConfig(InventoryConfig.class, "simulator.inventory");
        this.resourcePackConfig = service.registerConfig(ResourcePackConfig.class, "simulator.resourcePack");
        this.lootBoxConfig = service.registerConfig(LootBoxConfig.class, "simulator.lootBox");
        this.statConfig = service.registerConfig(StatConfig.class, "simulator.stat");
        this.gameResourceConfig = service.registerConfig(GameResourceConfig.class, "simulator.resource");
        this.auraConfig = service.registerConfig(AuraConfig.class, "simulator.aura");
        this.petConfig = service.registerConfig(PetConfig.class, "simulator.pet");
        this.rebirthConfig = service.registerConfig(RebirthConfig.class, "simulator.rebirth");
        this.awakeningConfig = service.registerConfig(AwakeningConfig.class, "simulator.awakening");
        this.eventConfig = service.registerConfig(EventConfig.class, "simulator.event");
        this.worldDisplayConfig = service.registerConfig(WorldDisplayConfig.class, "simulator.visual.worldDisplay");
        this.upgradeTreeConfig = service.registerConfig(UpgradeTreeConfig.class, "simulator.upgradeTree");
    }

    @Override
    public void init() {
        ConfigFormatRegistry formatRegistry = ConfigFormatRegistry.defaultRegistry();
        this.configService = new ConfigurationService(objectMapper, formatRegistry);
        configService.registerProvider(new ClasspathConfigProvider("config", formatRegistry));
        configService.registerProvider(
                GitConfigProvider.builder()
                        .formatRegistry(formatRegistry)
                        .username(username)
                        .token(token)
                        .gitUrl(gitUrl)
                        .branch(branch)
                        .build()
        );
        configService.setProfiles(SimulatorPlugin.PROFILE);
        registerConfigs(configService);
        configService.reload();
    }

}
