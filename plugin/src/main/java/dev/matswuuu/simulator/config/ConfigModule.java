package dev.matswuuu.simulator.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.achievement.config.AchievementConfig;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.chat.config.ChatConfig;
import dev.matswuuu.simulator.game.aura.config.AuraConfig;
import dev.matswuuu.simulator.game.booster.config.BoosterItemConfig;
import dev.matswuuu.simulator.game.perk.config.PerkConfig;
import dev.matswuuu.simulator.game.pet.config.PetConfig;
import dev.matswuuu.simulator.donate.config.DonateConfig;
import dev.matswuuu.simulator.event.config.EventConfig;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.leaderboard.config.LeaderboardConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.mongo.MongoConfig;
import dev.matswuuu.simulator.openstat.config.OpenStatConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.config.PlayerConfig;
import dev.matswuuu.simulator.vip.config.VipConfig;
import dev.matswuuu.simulator.player.inventory.InventoryConfig;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.rank.config.RankConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.shop.config.ShopConfig;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.visual.VisualObjectConfig;
import dev.matswuuu.simulator.visual.donate.DonateButtonConfig;
import dev.matswuuu.simulator.visual.text.VisualTextConfig;
import dev.matswuuu.simulator.visual.tutorial.TutorialButtonConfig;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayConfig;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.simulator.world.config.DecorativeBlockConfig;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.function.Predicate;

@Getter
public abstract class ConfigModule extends BaseConfigModule {

    private ConfigSupplier<MongoConfig> mongoConfig;
    private ConfigSupplier<PlayerConfig> playerConfig;
    private ConfigSupplier<DonateConfig> donateConfig;
    private ConfigSupplier<VipConfig> vipConfig;
    private ConfigSupplier<LeaderboardConfig> leaderboardConfig;
    private ConfigSupplier<WorldConfig> worldConfig;
    private ConfigSupplier<DecorativeBlockConfig> decorativeBlockConfig;
    private ConfigSupplier<InventoryConfig> inventoryConfig;
    private ConfigSupplier<LootBoxConfig> lootBoxConfig;
    private ConfigSupplier<StatConfig> statConfig;
    private ConfigSupplier<GameResourceConfig> gameResourceConfig;
    private ConfigSupplier<BoosterItemConfig> boosterItemConfig;
    private ConfigSupplier<AuraConfig> auraConfig;
    private ConfigSupplier<PetConfig> petConfig;
    private ConfigSupplier<PerkConfig> perkConfig;
    private ConfigSupplier<ShopConfig> shopConfig;
    private ConfigSupplier<RebirthConfig> rebirthConfig;
    private ConfigSupplier<GuideConfig> guideConfig;
    private ConfigSupplier<AwakeningConfig> awakeningConfig;
    private ConfigSupplier<EventConfig> eventConfig;
    private ConfigSupplier<WorldDisplayConfig> worldDisplayConfig;
    private ConfigSupplier<DonateButtonConfig> donateButtonConfig;
    private ConfigSupplier<TutorialButtonConfig> tutorialButtonConfig;
    private ConfigSupplier<VisualTextConfig> visualTextConfig;
    private ConfigSupplier<VisualObjectConfig> visualObjectConfig;
    private ConfigSupplier<BattlePassConfig> battlePassConfig;
    private ConfigSupplier<QuestConfig> questConfig;
    private ConfigSupplier<ChatConfig> chatConfig;
    private ConfigSupplier<OpenStatConfig> openStatConfig;
    private ConfigSupplier<AchievementConfig> achievementConfig;
    private ConfigSupplier<RankConfig> rankConfig;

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
        this.vipConfig = service.registerConfig(VipConfig.class, "simulator.donate.vip");
        this.leaderboardConfig = service.registerConfig(LeaderboardConfig.class, "simulator.leaderboard");
        this.worldConfig = service.registerConfig(WorldConfig.class, "simulator.world");
        this.decorativeBlockConfig = service.registerConfig(DecorativeBlockConfig.class, "simulator.decorativeBlocks");
        this.inventoryConfig = service.registerConfig(InventoryConfig.class, "simulator.inventory");
        this.lootBoxConfig = service.registerConfig(LootBoxConfig.class, "simulator.lootBox");
        this.statConfig = service.registerConfig(StatConfig.class, "simulator.stat");
        this.gameResourceConfig = service.registerConfig(GameResourceConfig.class, "simulator.resource");
        this.boosterItemConfig = service.registerConfig(BoosterItemConfig.class, "simulator.booster");
        this.auraConfig = service.registerConfig(AuraConfig.class, "simulator.aura");
        this.petConfig = service.registerConfig(PetConfig.class, "simulator.pet");
        this.perkConfig = service.registerConfig(PerkConfig.class, "simulator.perk");
        this.shopConfig = service.registerConfig(ShopConfig.class, "simulator.shop");
        this.rebirthConfig = service.registerConfig(RebirthConfig.class, "simulator.rebirth");
        this.guideConfig = service.registerConfig(GuideConfig.class, "simulator.guide");
        this.awakeningConfig = service.registerConfig(AwakeningConfig.class, "simulator.awakening");
        this.eventConfig = service.registerConfig(EventConfig.class, "simulator.event");
        this.worldDisplayConfig = service.registerConfig(WorldDisplayConfig.class, "simulator.visual.worldDisplay");
        this.donateButtonConfig = service.registerConfig(DonateButtonConfig.class, "simulator.visual.donateButton");
        this.tutorialButtonConfig = service.registerConfig(TutorialButtonConfig.class, "simulator.visual.tutorialButton");
        this.visualTextConfig = service.registerConfig(VisualTextConfig.class, "simulator.visual.text");
        this.visualObjectConfig = service.registerConfig(VisualObjectConfig.class, "simulator.visual.object");
        this.battlePassConfig = service.registerConfig(BattlePassConfig.class, "simulator.battlePass");
        this.questConfig = service.registerConfig(QuestConfig.class, "simulator.quest");
        this.chatConfig = service.registerConfig(ChatConfig.class, "simulator.chat");
        this.openStatConfig = service.registerConfig(OpenStatConfig.class, "simulator.openStat");
        this.achievementConfig = service.registerConfig(AchievementConfig.class, "simulator.achievement");
        this.rankConfig = service.registerConfig(RankConfig.class, "simulator.rank");
    }

}
