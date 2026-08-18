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

import java.nio.file.Path;
import java.util.function.Predicate;

public abstract class ConfigModule extends BaseConfigModule {

    @Getter
    private ConfigurationService configService;

    @Getter
    private ConfigSupplier<MongoConfig> mongoConfig;
    @Getter
    private ConfigSupplier<PlayerConfig> playerConfig;
    @Getter
    private ConfigSupplier<DonateConfig> donateConfig;
    @Getter
    private ConfigSupplier<LeaderboardConfig> leaderboardConfig;
    @Getter
    private ConfigSupplier<WorldConfig> worldConfig;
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

    public ConfigModule(ObjectMapper objectMapper,
                        String username,
                        String token,
                        String gitUrl,
                        String branch) {
        super(objectMapper, username, token, gitUrl, branch);;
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

    public abstract Predicate<Path> getConfigFilter();

    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);

        this.mongoConfig = service.registerConfig(MongoConfig.class, "simulator.database.mongo");
        this.playerConfig = service.registerConfig(PlayerConfig.class, "simulator.player");
        this.donateConfig = service.registerConfig(DonateConfig.class, "simulator.donate");
        this.leaderboardConfig = service.registerConfig(LeaderboardConfig.class, "simulator.leaderboard");
        this.worldConfig = service.registerConfig(WorldConfig.class, "simulator.world");
        this.inventoryConfig = service.registerConfig(InventoryConfig.class, "simulator.inventory");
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

}
