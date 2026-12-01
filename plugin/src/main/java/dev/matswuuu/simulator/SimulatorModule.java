package dev.matswuuu.simulator;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.wada.world.LocationProvider;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.achievement.AchievementRequirementContext;
import dev.matswuuu.simulator.achievement.AchievementRequirementDelegateListener;
import dev.matswuuu.simulator.achievement.AchievementService;
import dev.matswuuu.message.MessageServiceImpl;
import dev.matswuuu.message.queue.DeferredMessageHandler;
import dev.matswuuu.message.queue.QueueInfo;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.awakening.AwakeningMenu;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalystDonateProcessor;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalystFactory;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.awakening.listener.AwakeningItemsRequestListener;
import dev.matswuuu.simulator.awakening.listener.AwakeningPurchaseListener;
import dev.matswuuu.simulator.awakening.listener.PlayerFlexibleNpcInteractAwakeningEventListener;
import dev.matswuuu.simulator.battlepass.*;
import dev.matswuuu.simulator.battlepass.command.BattlePassCommand;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.battlepass.listener.BattlePassGiftEventListener;
import dev.matswuuu.simulator.battlepass.listener.BattlePassPurchaseEventListener;
import dev.matswuuu.simulator.battlepass.listener.BattlePassRewardEventListener;
import dev.matswuuu.simulator.battlepass.listener.BattlePassSkipLevelEventListener;
import dev.matswuuu.simulator.battlepass.listener.PlayerFlexibleNpcInteractBattlePassEventListener;
import dev.matswuuu.simulator.battlepass.tooltip.GameObjectTooltipProvider;
import dev.matswuuu.simulator.block.CancellableBlockListener;
import dev.matswuuu.simulator.booster.BoosterDonateProcessor;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.booster.command.BoosterCommand;
import dev.matswuuu.simulator.booster.command.BoosterThxCommand;
import dev.matswuuu.simulator.booster.handler.GlobalStatBoosterHandler;
import dev.matswuuu.simulator.booster.handler.LocalStatBoosterHandler;
import dev.matswuuu.simulator.chat.ChatService;
import dev.matswuuu.simulator.chat.command.SimAlertCommand;
import dev.matswuuu.simulator.chat.listener.PlayerChatListener;
import dev.matswuuu.simulator.config.ConfigModule;
import dev.matswuuu.simulator.config.command.ReloadConfigCommand;
import dev.matswuuu.simulator.core.realm.RealmInitializer;
import dev.matswuuu.simulator.core.command.CommandListCommand;
import dev.matswuuu.simulator.core.realm.command.BlockRealmCommand;
import dev.matswuuu.simulator.donate.BundleDonateProcessor;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.DonateTransactionService;
import dev.matswuuu.simulator.donate.RezonitDonateProcessor;
import dev.matswuuu.simulator.donate.SimulatorBalanceProvider;
import dev.matswuuu.simulator.donate.customizer.BundleAvailabilityDonateCustomizer;
import dev.matswuuu.simulator.donate.customizer.DiscountDonateCustomizer;
import dev.matswuuu.simulator.donate.customizer.SimulatorDonateCustomizer;
import dev.matswuuu.simulator.donate.command.GiveFakeBalanceCommand;
import dev.matswuuu.simulator.donate.command.OpenDonateMenuCommand;
import dev.matswuuu.simulator.donate.listener.BuyDonateProductPayloadListener;
import dev.matswuuu.simulator.donate.listener.GetDonatePurchaseStatePayloadListener;
import dev.matswuuu.simulator.donate.listener.PlayerDonateEventListener;
import dev.matswuuu.simulator.donate.listener.PlayerFlexibleNpcInteractDonateEventListener;
import dev.matswuuu.simulator.donate.listener.RequestDonateProductPayloadListener;
import dev.matswuuu.simulator.event.EventDonateProcessor;
import dev.matswuuu.simulator.event.EventMenu;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.event.command.StartEventCommand;
import dev.matswuuu.simulator.event.listener.EventRegisterRequestPayloadListener;
import dev.matswuuu.simulator.event.listener.PlayerFlexibleNpcInteractEventEventListener;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.GameObjectSorterDonateProcessor;
import dev.matswuuu.simulator.game.aura.AuraFactory;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.aura.inventory.AuraDeletePayloadItemsListener;
import dev.matswuuu.simulator.game.booster.StatBoosterItem;
import dev.matswuuu.simulator.game.booster.BoosterItemFactory;
import dev.matswuuu.simulator.game.booster.UseBoosterItemHandler;
import dev.matswuuu.simulator.game.aura.inventory.AuraSelectableItemUpdateListener;
import dev.matswuuu.simulator.game.aura.inventory.RequestLoadItemsAuraPayloadListener;
import dev.matswuuu.simulator.game.perk.*;
import dev.matswuuu.simulator.game.pet.PetDonateProcessor;
import dev.matswuuu.simulator.game.pet.PetFactory;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.pet.PetSettingsHandler;
import dev.matswuuu.simulator.game.pet.inventory.PetDeleteItemsPayloadListener;
import dev.matswuuu.simulator.game.pet.inventory.PetSelectableItemUpdateListener;
import dev.matswuuu.simulator.game.pet.inventory.RequestLoadItemsPetPayloadListener;
import dev.matswuuu.simulator.game.pet.inventory.RequestSortingStatsPetPayloadListener;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.GameResourceFactory;
import dev.matswuuu.simulator.game.resource.command.AddResourceCommand;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.guide.GuideMenu;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideProgressService;
import dev.matswuuu.simulator.guide.GuideRequirementCompletedListener;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.guide.LocationRequirementStageHandler;
import dev.matswuuu.simulator.guide.HintStageHandler;
import dev.matswuuu.simulator.guide.TalkWithNpcStageHandler;
import dev.matswuuu.simulator.guide.command.GuideCommand;
import dev.matswuuu.simulator.guide.progress.GuideHudProgressView;
import dev.matswuuu.simulator.notification.GameNotificationService;
import dev.matswuuu.simulator.openstat.OpenStatStatisticsService;
import dev.matswuuu.simulator.quest.QuestRequirementDelegateListener;
import dev.matswuuu.simulator.rebirth.RebirthRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AwakeObjectRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.BuyShopProductRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.world.GoToPointRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.OpenLootBoxRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.world.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.guide.listener.HintWorldChangeListener;
import dev.matswuuu.simulator.guide.listener.PlayerFlexibleNpcInteractGuideEventListener;
import dev.matswuuu.simulator.glossary.GlossaryMenu;
import dev.matswuuu.simulator.glossary.GlossaryService;
import dev.matswuuu.simulator.glossary.LootBoxDetailsProvider;
import dev.matswuuu.simulator.glossary.command.OpenGlossaryMenuCommand;
import dev.matswuuu.simulator.glossary.listener.PlayerFlexibleNpcInteractGlossaryEventListener;
import dev.matswuuu.simulator.glossary.listener.RequestGlossaryItemsPayloadListener;
import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import dev.matswuuu.simulator.leaderboard.command.LeaderboardCommand;
import dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerResourceLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerStatisticsLeaderboardDataProvider;
import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.LootBoxDonateProcessor;
import dev.matswuuu.simulator.lootbox.LootBoxMenu;
import dev.matswuuu.simulator.lootbox.LootBoxService;
import dev.matswuuu.simulator.lootbox.ServerLootBox;
import dev.matswuuu.simulator.lootbox.adapter.DonateCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.adapter.GameResourceCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.listener.BanLootBoxRewardPayloadListener;
import dev.matswuuu.simulator.lootbox.listener.PlayerInteractLootBoxEventListener;
import dev.matswuuu.simulator.lootbox.listener.RollLootBoxPayloadListener;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.menu.RemoteMenu;
import dev.matswuuu.simulator.permission.PermissionListener;
import dev.matswuuu.simulator.permission.PermissionService;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.*;
import dev.matswuuu.simulator.player.command.ClearPlayerDataCommand;
import dev.matswuuu.simulator.player.command.ItemCommand;
import dev.matswuuu.simulator.player.command.OpenInventoryCommand;
import dev.matswuuu.simulator.player.donate.CargoModuleDonateProcessor;
import dev.matswuuu.simulator.player.donate.VipDonateProcessor;
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestInventoryModalItemsPayloadListener;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsOtherPayloadListener;
import dev.matswuuu.simulator.player.listener.CancellablePlayerListener;
import dev.matswuuu.simulator.player.listener.ModLoadedEventListener;
import dev.matswuuu.simulator.player.listener.PlayerDataLoadEventListener;
import dev.matswuuu.simulator.player.listener.PlayerJoinEventListener;
import dev.matswuuu.simulator.rebirth.talent.ResetRebirthTalentTreeDonateProcessor;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.CollectResourceRequirement;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.guide.GuideRequirementDelegateListener;
import dev.matswuuu.simulator.requirement.handler.CompleteQuestRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.JoinEventRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.LogInRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.PlayTimeRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.UseItemRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.rebirth.RebirthRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.rebirth.RebornRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.ResourceRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.CollectResourceRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.world.TeleportToWorldRequirementHandler;
import dev.matswuuu.simulator.requirement.handler.world.WorldRequirementHandler;
import dev.matswuuu.simulator.requirement.listener.*;
import dev.matswuuu.simulator.restart.RestartService;
import dev.matswuuu.simulator.restart.command.RestartCommand;
import dev.matswuuu.simulator.quest.QuestHudProvider;
import dev.matswuuu.simulator.quest.QuestMenu;
import dev.matswuuu.simulator.quest.QuestRequirementContext;
import dev.matswuuu.simulator.quest.QuestRequirementCompletedListener;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.quest.command.QuestCommand;
import dev.matswuuu.simulator.quest.listener.ClaimQuestPayloadListener;
import dev.matswuuu.simulator.quest.listener.PlayerFlexibleNpcInteractQuestEventListener;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.rank.RankMenu;
import dev.matswuuu.simulator.rank.RankRequirementContext;
import dev.matswuuu.simulator.rank.RankRequirementDelegateListener;
import dev.matswuuu.simulator.rank.RankService;
import dev.matswuuu.simulator.rank.command.RankCommand;
import dev.matswuuu.simulator.rank.listener.RequestRankMenuPayloadListener;
import dev.matswuuu.simulator.rebirth.RebirthMenu;
import dev.matswuuu.simulator.rebirth.RebirthService;
import dev.matswuuu.simulator.rebirth.command.RebirthCommand;
import dev.matswuuu.simulator.rebirth.listener.PlayerFlexibleNpcInteractRebirthEventListener;
import dev.matswuuu.simulator.rebirth.listener.PlayerRebornPayloadListener;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.reward.StatRewardEnrichingProvider;
import dev.matswuuu.simulator.settings.*;
import dev.matswuuu.simulator.settings.listener.PlayerSettingsRequestListener;
import dev.matswuuu.simulator.settings.listener.PlayerVisibilityListener;
import dev.matswuuu.simulator.shop.Shop;
import dev.matswuuu.simulator.shop.ShopMenu;
import dev.matswuuu.simulator.shop.ShopService;
import dev.matswuuu.simulator.shop.listener.PlayerFlexibleNpcInteractShopEventListener;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.rank.config.RankLevel;
import dev.matswuuu.simulator.rebirth.talent.TalentService;
import dev.matswuuu.simulator.rebirth.listener.OpenRebirthTalentTreeListener;
import dev.matswuuu.simulator.rebirth.talent.listener.RebirthTalentListener;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.tutorial.hint.TutorialHintService;
import dev.matswuuu.simulator.tutorial.hint.resolver.ElementHintTargetResolver;
import dev.matswuuu.simulator.tutorial.hint.resolver.EntityHintTargetResolver;
import dev.matswuuu.simulator.tutorial.hint.resolver.LocationHintTargetResolver;
import dev.matswuuu.simulator.tutorial.listener.PlayerFlexibleNpcInteractTutorialEventListener;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.handler.player.DonateRewardHandler;
import dev.matswuuu.simulator.reward.handler.player.PerkRewardHandler;
import dev.matswuuu.simulator.reward.handler.player.GameObjectRewardHandler;
import dev.matswuuu.simulator.reward.handler.player.StatRewardHandler;
import dev.matswuuu.simulator.vip.VipService;
import dev.matswuuu.simulator.vip.command.SwitchRealmVipCommand;
import dev.matswuuu.simulator.visual.VisualObjectListener;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.VisualObjectSwitcher;
import dev.matswuuu.simulator.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.visual.donate.listener.ClickDonateButtonPayloadListener;
import dev.matswuuu.simulator.visual.text.VisualTextManager;
import dev.matswuuu.simulator.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.visual.tutorial.listener.ClickTutorialButtonPayloadListener;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayManager;
import dev.matswuuu.simulator.whitelist.WhitelistService;
import dev.matswuuu.simulator.whitelist.listener.WhitelistListener;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.CustomBlockService;
import dev.matswuuu.simulator.world.DecorativeBlockService;
import dev.matswuuu.simulator.world.TeleportWorldMenu;
import dev.matswuuu.simulator.world.WorldRequirementContext;
import dev.matswuuu.simulator.world.command.GetWorldObjectsCommand;
import dev.matswuuu.simulator.world.command.OpenWorldTeleportMenuCommand;
import dev.matswuuu.simulator.world.command.UploadMapCommand;
import dev.matswuuu.simulator.world.command.WorldTeleportCommand;
import dev.matswuuu.simulator.world.listener.PlayerFlexibleNpcInteractWorldEventListener;
import dev.matswuuu.simulator.world.listener.RequestWorldDataPayloadListener;
import dev.matswuuu.simulator.world.listener.ZoneTransitionPayloadListener;
import dev.matswuuu.simulator.world.listener.WorldListener;
import dev.matswuuu.simulator.world.provider.LootBoxEntityProvider;
import dev.matswuuu.simulator.world.provider.NpcEntityProvider;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionService;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.IAddonsMenuManager;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.keybinding.data.KeyBinding;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.account.IAccountService;
import ru.cristalix.core.achivements.AchievementEnvironment;
import ru.cristalix.core.achivements.BukkitAchievementService;
import ru.cristalix.core.achivements.IAchievementService;
import ru.cristalix.core.chat.IChatService;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.cdncache.CdnCacheService;
import ru.cristalix.core.cdncache.ICdnCacheService;
import ru.cristalix.core.coupons.CouponsService;
import ru.cristalix.core.coupons.ICouponsService;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.database.nosql.mongo.IMongoDatabase;
import ru.cristalix.core.invoice.IInvoiceService;
import ru.cristalix.core.invoice.InvoiceService;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapService;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.openstat.IOpenStatService;
import ru.cristalix.core.openstat.OpenStatService;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.spectate.ISpectateService;
import ru.cristalix.core.statistic.IPlayerStatisticService;
import ru.cristalix.core.statistic.MongoPlayerStatisticService;
import ru.cristalix.core.transfer.ITransferService;
import ru.cristalix.core.realm.RealmStatus;
import ru.cristalix.core.tab.ITabService;
import ru.cristalix.core.transfer.TransferService;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public abstract class SimulatorModule<T extends ConfigModule> extends AbstractModule<T> {

    protected MessageService messageService;
    protected RequirementService requirementService;
    protected RewardService rewardService;
    protected GuideService guideService;
    protected GuideProgressService guideProgressService;
    /**
     * Both a requirement listener and a Bukkit listener, so it is kept as a field to be
     * reachable from {@link #registerEventListeners()}.
     */
    protected TalkWithNpcRequirementListener talkWithNpcRequirementListener;
    protected PermissionService permissionService;
    protected WhitelistService whitelistService;
    protected DonateService donateService;
    protected SimulatorWorldService worldService;
    protected CustomBlockService customBlockService;
    protected DecorativeBlockService decorativeBlockService;
    protected ZoneIntersectionService zoneIntersectionService;
    protected FakeMiningService fakeMiningService;
    protected ResourcePackService resourcePackService;
    protected LeaderboardService leaderboardService;
    protected StatService statService;
    protected GameObjectService gameObjectService;
    protected AuraService auraService;
    protected PetService petService;
    protected PerkService perkService;
    protected LootBoxService lootBoxService;
    protected RebirthService rebirthService;
    protected TalentService talentService;
    protected AwakeningService awakeningService;
    protected EventService eventService;
    protected RestartService restartService;
    protected ChatService chatService;
    protected QuestService questService;
    protected QuestHudProvider questHudProvider;
    protected RankService rankService;
    protected RankRequirementDelegateListener rankRequirementDelegateListener;
    protected BattlePassService battlePassService;
    protected BoosterService boosterService;
    protected VisualObjectService visualObjectService;
    protected WorldDisplayManager worldDisplayManager;
    protected MenuService menuService;
    protected ShopService shopService;
    protected GlossaryService glossaryService;
    protected GameNotificationService notificationService;
    protected TutorialHintService tutorialHintService;
    protected HintStageHandler hintStageHandler;
    protected PlayerSettingsService settingsService;
    protected PlayerVisibilityService visibilityService;
    protected PlayerStatisticsService playerStatisticsService;
    /**
     * {@code null} when the OpenStat environment ({@code PROJECT_KEY}, {@code GAME_ID}) is not set.
     */
    protected OpenStatStatisticsService openStatStatisticsService;
    protected VipService vipService;
    protected DonateButtonManager donateButtonManager;
    protected TutorialButtonManager tutorialButtonManager;
    protected VisualTextManager visualTextManager;
    protected VisualObjectSwitcher visualObjectSwitcher;

    protected InventoryMenu inventoryMenu;
    protected ShopMenu shopMenu;
    protected LootBoxMenu lootBoxMenu;
    protected RebirthMenu rebirthMenu;
    protected AwakeningMenu awakeningMenu;
    protected EventMenu eventMenu;
    protected QuestMenu questMenu;
    protected BattlePassMenu battlePassMenu;
    protected RankMenu rankMenu;
    protected HudService hudService;
    protected TeleportWorldMenu teleportWorldMenu;
    protected GlossaryMenu glossaryMenu;
    protected GuideMenu guideMenu;
    protected RemoteMenu remoteMenu;

    protected QuestRequirementDelegateListener questRequirementDelegateListener;
    protected BattlePassRequirementDelegateListener battlePassRequirementDelegateListener;
    protected GuideRequirementDelegateListener guideRequirementDelegateListener;
    protected AchievementRequirementDelegateListener achievementRequirementDelegateListener;
    protected AchievementService achievementService;
    protected SimulatorDonateCustomizer donateCustomizer;

    protected SimulatorPlayerService<?> playerService;
    protected SimulatorPlayerFactory<?> playerFactory;
    protected SimulatorPlayerInitializer<?> playerInitializer;

    public SimulatorModule(Plugin plugin,
                           ObjectMapper objectMapper,
                           T configModule) {
        super(plugin, objectMapper, configModule);
    }

    protected abstract SimulatorPlayerFactory<?> getPlayerFactory();

    protected abstract SimulatorPlayerInitializer<?> getPlayerInitializer();

    protected abstract SimulatorPlayerService<?> getPlayerService();

    @Override
    protected void registerEventListeners() {
        CoreApi coreApi = CoreApi.get();
        PluginManager pluginManager = plugin.getServer().getPluginManager();

        DeferredMessageHandler messageHandler = new DeferredMessageHandler(plugin, "sim:mod-loaded");
        messageHandler.addQueueInfo(new QueueInfo("sim", Set.of("simulator-mod"), QueueInfo.Action.PASS));
        pluginManager.registerEvents(messageHandler, plugin);

        pluginManager.registerEvents(zoneIntersectionService, plugin);
        pluginManager.registerEvents(new PlayerDataLoadEventListener(
                playerFactory, playerInitializer, objectMapper, this::onResourceGain), plugin);
        pluginManager.registerEvents(new PlayerJoinEventListener(playerInitializer, ITabService.get(), requirementService), plugin);
        pluginManager.registerEvents(new PlayerVisibilityListener(visibilityService), plugin);
        pluginManager.registerEvents(new ModLoadedEventListener(playerInitializer, messageHandler), plugin);
        pluginManager.registerEvents(new CancellablePlayerListener(worldService), plugin);
        pluginManager.registerEvents(new CancellableBlockListener(), plugin);
        pluginManager.registerEvents(new PermissionListener(permissionService, plugin, ITabService.get()), plugin);
        pluginManager.registerEvents(new WhitelistListener(whitelistService, IPermissionService.get(), coreApi.bus()), plugin);
        pluginManager.registerEvents(new VisualObjectListener(visualObjectService), plugin);
        pluginManager.registerEvents(new RebirthTalentListener(talentService), plugin);
        pluginManager.registerEvents(new PlayerChatListener(IRealmService.get(), coreApi.getSocketClient(), chatService), plugin);

        pluginManager.registerEvents(new WorldListener(worldService, zoneIntersectionService), plugin);
        pluginManager.registerEvents(new PlayerInteractLootBoxEventListener(lootBoxService, lootBoxMenu), plugin);
        pluginManager.registerEvents(new PlayerDonateEventListener(donateService, donateButtonManager), plugin);

        pluginManager.registerEvents(new PlayerFlexibleNpcInteractShopEventListener(shopMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractRebirthEventListener(rebirthMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractAwakeningEventListener(awakeningMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractEventEventListener(eventMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractWorldEventListener(teleportWorldMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractGlossaryEventListener(glossaryMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractGuideEventListener(guideMenu), plugin);
        pluginManager.registerEvents(new HintWorldChangeListener(hintStageHandler), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractQuestEventListener(questMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractBattlePassEventListener(battlePassMenu), plugin);
        pluginManager.registerEvents(talkWithNpcRequirementListener, plugin);
        pluginManager.registerEvents(new BattlePassPurchaseEventListener(donateService, configModule.getBattlePassConfig()), plugin);
        pluginManager.registerEvents(new BattlePassGiftEventListener(battlePassService, donateService, IAccountService.get()), plugin);
        pluginManager.registerEvents(new BattlePassRewardEventListener(rewardService, configModule.getBattlePassConfig()), plugin);
        pluginManager.registerEvents(new BattlePassSkipLevelEventListener(donateService, configModule.getBattlePassConfig(), plugin), plugin);

        IAddonsMenuManager menuManager = WadaAddons.get().getMenuManager();
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractDonateEventListener(menuManager.getDonateMenu()), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractTutorialEventListener(menuManager.getTutorialMenu()), plugin);
    }

    private void onResourceGain(SimulatorPlayer player, String resourceName, BigNumber amount) {
        requirementService.callListeners(player, CollectResourceRequirement.class,
                new RequirementListener.Context(Map.of(
                        CollectResourceRequirement.RESOURCE_NAME, resourceName,
                        CollectResourceRequirement.AMOUNT, amount)));
    }

    @Override
    protected void registerMessageListeners() {
        messageService.registerListener(new RequestLoadItemsOtherPayloadListener(inventoryMenu));
        messageService.registerListener(new RequestLoadItemsAuraPayloadListener(inventoryMenu));
        messageService.registerListener(new RequestLoadItemsPetPayloadListener(petService, inventoryMenu));
        messageService.registerListener(new RequestInventoryModalItemsPayloadListener(messageService, configModule.getInventoryConfig()));
        messageService.registerListener(new RequestSortingStatsPetPayloadListener(gameObjectService, messageService));
        messageService.registerListener(new AuraSelectableItemUpdateListener(auraService));
        messageService.registerListener(new AuraDeletePayloadItemsListener(auraService));
        messageService.registerListener(new PetSelectableItemUpdateListener(petService));
        messageService.registerListener(new PetDeleteItemsPayloadListener(petService));
        messageService.registerListener(new RequestDonateProductPayloadListener(donateService, messageService));
        messageService.registerListener(new BuyDonateProductPayloadListener(donateService, messageService));
        messageService.registerListener(new GetDonatePurchaseStatePayloadListener(messageService));
        messageService.registerListener(new RollLootBoxPayloadListener(lootBoxService, menuService, messageService));
        messageService.registerListener(new BanLootBoxRewardPayloadListener(lootBoxService));
        messageService.registerListener(new PlayerRebornPayloadListener(rebirthService));
        messageService.registerListener(new OpenRebirthTalentTreeListener(talentService));
        messageService.registerListener(new AwakeningItemsRequestListener(awakeningService, messageService));
        messageService.registerListener(new AwakeningPurchaseListener(awakeningService, playerService));
        messageService.registerListener(new PlayerSettingsRequestListener(messageService));
        messageService.registerListener(new RequestWorldDataPayloadListener(worldService, requirementService, messageService, configModule.getWorldConfig()));
        messageService.registerListener(new EventRegisterRequestPayloadListener(eventService, menuService));
        messageService.registerListener(new RequestGlossaryItemsPayloadListener(glossaryMenu));
        messageService.registerListener(new ClickDonateButtonPayloadListener(donateButtonManager));
        messageService.registerListener(new ClickTutorialButtonPayloadListener(tutorialButtonManager));
        messageService.registerListener(new UseBoosterItemHandler(playerService, boosterService, messageService, requirementService));
        messageService.registerListener(new ZoneTransitionPayloadListener(worldService, zoneIntersectionService));
        messageService.registerListener(new RequestRankMenuPayloadListener(rankMenu));
    }

    @Override
    protected void registerCommands() {
        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);
        commanderService.registerCommand(new ReloadConfigCommand(executor, configModule.getConfigService()));
        commanderService.registerCommand(new BlockRealmCommand(IRealmService.get()));
        commanderService.registerCommand(new RestartCommand(CoreApi.get().getSocketClient()));
        commanderService.registerCommand(new SimAlertCommand(CoreApi.get().getSocketClient()));
        commanderService.registerCommand(new LeaderboardCommand(leaderboardService));
        commanderService.registerCommand(new ClearPlayerDataCommand());
        commanderService.registerCommand(new OpenInventoryCommand(inventoryMenu));
        commanderService.registerCommand(new ItemCommand(
                gameObjectService, playerService, auraService, petService));
        commanderService.registerCommand(new OpenDonateMenuCommand());
//        commanderService.registerCommand(new RemoteMenuCommand(remoteMenu));
        commanderService.registerCommand(new GiveFakeBalanceCommand());
        commanderService.registerCommand(new AddResourceCommand());
        commanderService.registerCommand(new OpenWorldTeleportMenuCommand(teleportWorldMenu));
        commanderService.registerCommand(new WorldTeleportCommand(worldService));
        commanderService.registerCommand(new GetWorldObjectsCommand(worldService, objectMapper));
        commanderService.registerCommand(new UploadMapCommand(IMapService.get(), worldService, executor));
        commanderService.registerCommand(new OpenGlossaryMenuCommand(glossaryMenu));
        commanderService.registerCommand(new StartEventCommand(eventService,
                CoreApi.get().getSocketClient(), SimulatorPlugin.NAMESPACE));
        commanderService.registerCommand(new GuideCommand(guideService, guideMenu));
        commanderService.registerCommand(new QuestCommand(questMenu));
        commanderService.registerCommand(new BattlePassCommand(battlePassMenu));
        commanderService.registerCommand(new BoosterCommand(boosterService));
        commanderService.registerCommand(new RebirthCommand());
        commanderService.registerCommand(new BoosterThxCommand(boosterService));
        commanderService.registerCommand(new SwitchRealmVipCommand(IRealmService.get(), ITransferService.get()));
        commanderService.registerCommand(new RankCommand(rankMenu));
        commanderService.registerCommand(new CommandListCommand(commanderService));
    }

    protected void registerStatConfig(ConfigSupplier<? extends GameObjectConfig> config) {
        gameObjectService.registerConfig(config);
        statService.registerEnrichingProvider(new EnrichingStatsProvider() {
            @Override
            public Collection<StatRangeSet> getStatRanges() {
                return config.get().getDefinitions().stream()
                        .filter(definition -> definition instanceof HasStatsDefinition)
                        .map(definition -> ((HasStatsDefinition) definition).getStats())
                        .toList();
            }
        });
    }

    protected <C> void enrichRewards(ConfigSupplier<C> config,
                                     Function<C, Collection<? extends HasRewards>> function) {
        rewardService.enrich(function.apply(config.get()));
        config.onReload(c -> rewardService.enrich(function.apply(c)));
    }

    @Override
    public void preInit() {
        GameObject.REGISTRY.registerSubtype(GameResource.TYPE, GameResource.class);
        GameObject.REGISTRY.registerSubtype(StatBoosterItem.TYPE, StatBoosterItem.class);
        GameObject.REGISTRY.registerSubtype(AwakeningProtectionCatalyst.TYPE, AwakeningProtectionCatalyst.class);
        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
        GameObject.REGISTRY.registerSubtype(Perk.TYPE, Perk.class);
        GameObject.REGISTRY.registerSubtype(VipPerk.TYPE, VipPerk.class);

        CoreApi coreApi = CoreApi.get();
        ISocketClient socketClient = coreApi.getSocketClient();

        IMapService mapService = new MapService();
        coreApi.registerService(IMapService.class, mapService);
        IInvoiceService invoiceService = new InvoiceService(socketClient);
        coreApi.registerService(IInvoiceService.class, invoiceService);
        ICouponsService couponsService = new CouponsService(socketClient);
        coreApi.registerService(ICouponsService.class, couponsService);
        ITransferService transferService = new TransferService(socketClient);
        coreApi.registerService(ITransferService.class, transferService);
        ICdnCacheService cdnCacheService = new CdnCacheService(socketClient);
        coreApi.registerService(ICdnCacheService.class, cdnCacheService);
        AchievementEnvironment achievementEnvironment = configModule.getAchievementConfig().get().getEnvironment();
        IAchievementService coreAchievementService = new BukkitAchievementService(socketClient, achievementEnvironment);
        coreApi.registerService(IAchievementService.class, coreAchievementService);

        IPermissionService permissionService = coreApi.getService(IPermissionService.class);
        ITabService tabService = coreApi.getService(ITabService.class);
        IPlayerDataService playerDataService = coreApi.getService(IPlayerDataService.class);

        this.messageService = new MessageServiceImpl(plugin, objectMapper);
        this.visualObjectService = new VisualObjectService(messageService);

        this.requirementService = new RequirementService();
        requirementService.addContextsProvider(simulatorPlayer ->
                simulatorPlayer.getQuestStore().getQuests().values().stream()
                        .map(quest -> new QuestRequirementContext(simulatorPlayer, quest))
                        .collect(Collectors.toSet())
        );
        requirementService.addContextProvider(GuideRequirementContext::new);
        requirementService.addContextsProvider(simulatorPlayer -> {
            BattlePassConfig config = configModule.getBattlePassConfig().get();

            List<RequirementContext> contexts = new ArrayList<>();
            for (BattlePassQuestCategory category : config.getQuestCategories()) {
                for (BattlePassQuest quest : category.getQuests()) {
                    contexts.add(new BattlePassRequirementContext(simulatorPlayer, category, quest));
                }
            }

            return contexts;
        });
        requirementService.addContextProvider(RebirthRequirementContext::new);
        requirementService.addContextProvider(WorldRequirementContext::new);

        this.achievementService = new AchievementService(coreAchievementService, requirementService, configModule.getAchievementConfig());
        this.achievementRequirementDelegateListener = new AchievementRequirementDelegateListener();
        requirementService.addContextsProvider(achievementService::getContexts);
        this.rankService = new RankService(configModule.getRankConfig());
        this.rankRequirementDelegateListener = new RankRequirementDelegateListener(rankService);
        requirementService.addContextsProvider(rankService::getContexts);
        Bukkit.getScheduler().runTaskTimer(plugin, achievementService::sync,
                AchievementService.SYNC_INTERVAL_TICKS, AchievementService.SYNC_INTERVAL_TICKS);

        this.hudService = new HudService(messageService);
        this.rewardService = new RewardService();

        this.worldService = new SimulatorWorldService(plugin, mapService, configModule.getWorldConfig(), requirementService);
        worldService.registerEntityProvider(new NpcEntityProvider());
        this.customBlockService = new CustomBlockService();
        this.decorativeBlockService = new DecorativeBlockService(configModule.getDecorativeBlockConfig());
        worldService.setDecorativeBlockService(decorativeBlockService);
        customBlockService.setDecorativeBlockService(decorativeBlockService);
        this.zoneIntersectionService = new ZoneIntersectionService(messageService);
        this.fakeMiningService = new FakeMiningService();
        Bukkit.getScheduler().runTaskTimer(plugin, fakeMiningService::tick, 0, FakeMiningService.TICKS_INTERVAL);

        LocationProvider locationProvider = properties -> worldService.requireLocation(properties.getLocation());
        configModule.getWadaConfigModule().init(locationProvider, Wada.get());
        configModule.getWadaAddonsConfigModule().init(WadaAddons.get());

        this.resourcePackService = new ResourcePackService(executor, cdnCacheService, configModule.getResourcePackConfig());
        this.permissionService = new PermissionService(IPermissionService.get(), configModule.getPermissionConfig());
        this.whitelistService = new WhitelistService(configModule.getWhitelistConfig(), permissionService);
        DonateTransactionService donateTransactionService = new DonateTransactionService(
                (IMongoDatabase) playerDataService.getDatabase(), configModule.getDonateConfig());
        this.donateService = new DonateService(invoiceService, couponsService, configModule.getDonateConfig(),
                donateTransactionService, IRealmService.get());
        this.vipService = new VipService(tabService);

        IPlayerStatisticService statisticService = new MongoPlayerStatisticService(playerDataService);
        coreApi.registerService(IPlayerStatisticService.class, statisticService);

        this.leaderboardService = new LeaderboardService(configModule.getLeaderboardConfig(), executor);
        leaderboardService.registerDataProvider(new PlayerStatisticsLeaderboardDataProvider(statisticService));
        leaderboardService.registerDataProvider(new PlayerDisplayNameLeaderboardDataProvider(permissionService));
        leaderboardService.registerDataProvider(new PlayerLeaderboardDataProvider(playerDataService));
        leaderboardService.registerDataProvider(new PlayerResourceLeaderboardDataProvider(playerDataService));
        executor.scheduleAtFixedRate(() -> {
            try {
                leaderboardService.updateLeaderboards(false);
            } catch (RuntimeException e) {
                log.error("Scheduled leaderboard update failed", e);
            }
        }, 0, 1, TimeUnit.MINUTES);

        this.playerService = getPlayerService();

        this.statService = new StatService(configModule.getStatConfig());
        // The rank bonuses are sent to the rank menu, which shows them by the display name of the stat.
        EnrichingStatsProvider rankBonusStats = new EnrichingStatsProvider() {
            @Override
            public Collection<Stat> getStats() {
                return configModule.getRankConfig().get().getConditions().stream()
                        .flatMap(condition -> condition.getRanks().stream())
                        .map(RankLevel::getBonusStat)
                        .toList();
            }
        };
        statService.registerEnrichingProvider(rankBonusStats);
        configModule.getRankConfig().onReload(config -> rankBonusStats.getStats().forEach(statService::enrich));
        this.gameObjectService = new GameObjectService();
        this.menuService = new MenuService(messageService);

        this.awakeningService = new AwakeningService(visualObjectService, requirementService, menuService, plugin, configModule.getAwakeningConfig());

        gameObjectService.registerFactory(new GameResourceFactory());
        gameObjectService.registerFactory(new BoosterItemFactory(statService));
        gameObjectService.registerFactory(new AwakeningProtectionCatalystFactory());
        gameObjectService.registerFactory(new AuraFactory(statService, awakeningService));
        gameObjectService.registerFactory(new PetFactory(statService, awakeningService));
        gameObjectService.registerFactory(new PerkFactory());
        gameObjectService.registerFactory(new VipPerkFactory());

        gameObjectService.registerConfig(configModule.getGameResourceConfig());
        gameObjectService.registerConfig(configModule.getBoosterItemConfig());
        gameObjectService.registerConfig(configModule.getAwakeningConfig());
        registerStatConfig(configModule.getAuraConfig());
        registerStatConfig(configModule.getPetConfig());
        gameObjectService.registerConfig(configModule.getPerkConfig());

        this.auraService = new AuraService(playerService);
        this.petService = new PetService(playerService, configModule.getPetConfig());
        this.perkService = new PerkService(gameObjectService);

        this.lootBoxService = new LootBoxService(worldService, playerService, gameObjectService, configModule.getLootBoxConfig(), requirementService, visualObjectService);
        gameObjectService.getAllDefinitions(GameResourceDefinition.class)
                .forEach(definition -> lootBoxService.registerCurrencyAdapter(new GameResourceCurrencyAdapter(definition)));
        lootBoxService.registerCurrencyAdapter(new DonateCurrencyAdapter(donateService));
        worldService.registerEntityProvider(new LootBoxEntityProvider(lootBoxService, configModule.getLootBoxConfig()));

        this.rebirthService = new RebirthService(configModule.getRebirthConfig(), requirementService, rewardService);
        statService.registerEnrichingProvider(new StatRewardEnrichingProvider(() ->
                configModule.getRebirthConfig().get().getLevels().values()));
        statService.registerEnrichingProvider(new StatRewardEnrichingProvider(() ->
                configModule.getRebirthConfig().get().getTalentNodes().values()));

        GoToPointRequirementHandler goToPointRequirementHandler = new GoToPointRequirementHandler(worldService) {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }};
        TalkWithNpcRequirementHandler talkWithNpcRequirementHandler = new TalkWithNpcRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }};

        this.tutorialHintService = new TutorialHintService(messageService);
        tutorialHintService.registerTargetResolver(new ElementHintTargetResolver());
        tutorialHintService.registerTargetResolver(new EntityHintTargetResolver());
        tutorialHintService.registerTargetResolver(new LocationHintTargetResolver(worldService));

        this.guideProgressService = new GuideProgressService(requirementService);
        this.guideService = new GuideService(
                requirementService,
                guideProgressService,
                configModule.getGuideConfig(),
                new GuideHudProgressView(guideProgressService, messageService),
                rebirthService.getRewardService());
        requirementService.registerCompletedListener(new GuideRequirementCompletedListener(guideService));
        statService.registerEnrichingProvider(new StatRewardEnrichingProvider(() ->
                configModule.getGuideConfig().get().getStages()));

        this.questRequirementDelegateListener = new QuestRequirementDelegateListener();
        var collectResourceListener = new CollectResourceRequirementListener(requirementService);
        collectResourceListener.addDelegate(questRequirementDelegateListener);
        requirementService.registerListener(collectResourceListener);
        this.battlePassService = new BattlePassService(configModule.getBattlePassConfig(), socketClient, playerDataService, requirementService);
        this.battlePassRequirementDelegateListener = new BattlePassRequirementDelegateListener();
        this.guideRequirementDelegateListener = new GuideRequirementDelegateListener(guideService);
        requirementService.registerListener(new GuideShopRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new OpenLootBoxRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new GuideAwakeRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new TeleportToWorldRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new JoinEventRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new RebornRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new CompleteQuestRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        this.talkWithNpcRequirementListener = new TalkWithNpcRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }};
        requirementService.registerListener(talkWithNpcRequirementListener);
        requirementService.registerListener(new LogInRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new UseItemRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        requirementService.registerListener(new PlayTimeRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
            addDelegate(rankRequirementDelegateListener);
        }});
        LocationRequirementStageHandler locationStageHandler = new LocationRequirementStageHandler();
        locationStageHandler.registerTargetProvider(GoToPointRequirement.class, goToPointRequirementHandler);
        guideService.registerStageHandler(locationStageHandler);
        guideService.registerStageHandler(new TalkWithNpcStageHandler());
        this.hintStageHandler = new HintStageHandler(tutorialHintService);
        guideService.registerStageHandler(hintStageHandler);
        Bukkit.getScheduler().runTaskTimer(plugin, guideService::updateAllProgress, 0, 20);

        rewardService.registerHandler(new StatRewardHandler(statService));
        rewardService.registerHandler(new GameObjectRewardHandler(gameObjectService, playerService, hudService));
        rewardService.registerHandler(new DonateRewardHandler(donateService, gameObjectService));
        rewardService.registerHandler(new PerkRewardHandler(perkService, gameObjectService, hudService));

        this.talentService = new TalentService(
                configModule.getWadaConfigModule().getTalentManagerCustomizer(),
                rewardService,
                configModule.getRebirthConfig()
        );

        this.worldDisplayManager = new WorldDisplayManager(visualObjectService, worldService, configModule.getWorldDisplayConfig());
        this.shopService = new ShopService(
                gameObjectService,
                playerService,
                configModule.getShopConfig(),
                requirementService,
                hudService
        );
        this.glossaryService = new GlossaryService();
        this.notificationService = new GameNotificationService(messageService);

        this.eventService = new EventService(socketClient, objectMapper, worldService, configModule.getEventConfig(), requirementService);
        Bukkit.getScheduler().runTaskTimer(plugin, eventService::updateTexts, 0, 20);

        this.restartService = new RestartService(socketClient,
                IRealmService.get(), ITransferService.get(), worldService, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, restartService::tick, 0, 20);

        this.chatService = new ChatService(socketClient, plugin, IChatService.get(), configModule.getChatConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, chatService::checkMessages,
                ChatService.CHECK_INTERVAL_TICKS, ChatService.CHECK_INTERVAL_TICKS);

        this.settingsService = new PlayerSettingsService(messageService);
        this.visibilityService = new PlayerVisibilityService(plugin, coreApi.getService(ISpectateService.class));
        Bukkit.getScheduler().runTaskTimer(plugin, visibilityService::syncListNames,
                PlayerVisibilityService.TAB_SYNC_INTERVAL_TICKS, PlayerVisibilityService.TAB_SYNC_INTERVAL_TICKS);
        settingsService.registerUpdateHandler(new PetSettingsHandler());
        settingsService.registerUpdateHandler(new AuraSettingsHandler());
        settingsService.registerUpdateHandler(visibilityService);
        SpeedSettingsHandler speedSettingsHandler = new SpeedSettingsHandler();
        settingsService.registerUpdateHandler(speedSettingsHandler);
        statService.registerStatRecalculatedListener(speedSettingsHandler);
        settingsService.registerUpdateHandler(decorativeBlockService);
        settingsService.registerUpdateHandler(new HideDecorativeNpcUpdateSettingsHandler());
        settingsService.registerUpdateHandler(new DisableNpcModelUpdateSettingsHandler());
        settingsService.registerUpdateHandler(locationStageHandler);

        this.playerStatisticsService = new PlayerStatisticsService(requirementService);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> playerStatisticsService.updatePlaytime(1000), 0, 20);


        String projectKey = System.getenv("PROJECT_KEY");
        String gameId = System.getenv("GAME_ID");
        String seasonKey = System.getenv().getOrDefault("SEASON_KEY", "default");

        if (StringUtils.isEmpty(projectKey)
                || StringUtils.isEmpty(gameId)
                || StringUtils.isEmpty(seasonKey)) {
            log.info("OpenStat is disabled, environment is not set. projectKeySet={}, gameIdSet={}",
                    projectKey != null && !projectKey.isBlank(), gameId != null && !gameId.isBlank());
        } else {
            IOpenStatService openStatService = new OpenStatService(
                    socketClient, projectKey, UUID.fromString(gameId), seasonKey);
            coreApi.registerService(IOpenStatService.class, openStatService);

            this.openStatStatisticsService = new OpenStatStatisticsService(
                    openStatService, configModule.getOpenStatConfig(), seasonKey);
            Bukkit.getScheduler().runTaskTimer(plugin, openStatStatisticsService::tick,
                    OpenStatStatisticsService.TICK_INTERVAL_TICKS, OpenStatStatisticsService.TICK_INTERVAL_TICKS);
        }

        donateService.registerProcessor(new BundleDonateProcessor(configModule.getDonateConfig()));
        donateService.registerProcessor(new LootBoxDonateProcessor(lootBoxService, perkService));
        donateService.registerProcessor(new PetDonateProcessor(perkService));
        donateService.registerProcessor(new RezonitDonateProcessor(playerService));
        donateService.registerProcessor(new AwakeningProtectionCatalystDonateProcessor(gameObjectService, playerService));
        donateService.registerProcessor(new EventDonateProcessor(eventService));
        donateService.registerProcessor(new CargoModuleDonateProcessor(perkService, playerService));
        donateService.registerProcessor(new VipDonateProcessor(configModule.getVipConfig(), vipService));
        donateService.registerProcessor(new GameObjectSorterDonateProcessor());
        donateService.registerProcessor(new ResetRebirthTalentTreeDonateProcessor(talentService));
        donateService.registerProcessor(new BattlePassPremiumDonateProcessor(configModule.getBattlePassConfig()));
        donateService.registerProcessor(new BattlePassSkipLevelDonateProcessor(configModule.getBattlePassConfig()));
        donateService.registerProcessor(new BattlePassGiftPremiumDonateProcessor(battlePassService));

        this.boosterService = new BoosterService(socketClient, tabService);
        boosterService.registerBoosterHandler(new GlobalStatBoosterHandler(statService, () -> boosterService.getRunningBoosters(), tabService, gameObjectService));
        boosterService.registerBoosterHandler(new LocalStatBoosterHandler(statService, () -> boosterService.getRunningBoosters()));
        boosterService.init();
        donateService.registerProcessor(new BoosterDonateProcessor(gameObjectService, playerService));

        this.donateButtonManager = new DonateButtonManager(visualObjectService, worldService, donateService, configModule.getDonateButtonConfig());
        this.tutorialButtonManager = new TutorialButtonManager(visualObjectService, worldService, configModule.getTutorialButtonConfig());
        this.visualTextManager = new VisualTextManager(visualObjectService, worldService, configModule.getVisualTextConfig());
        this.visualObjectSwitcher = new VisualObjectSwitcher(visualObjectService, plugin, configModule.getVisualObjectConfig());

        this.inventoryMenu = new InventoryMenu(permissionService, tabService, messageService, configModule.getInventoryConfig());
        this.shopMenu = new ShopMenu(shopService, menuService, messageService);
        this.lootBoxMenu = new LootBoxMenu(lootBoxService, messageService);
        this.rebirthMenu = new RebirthMenu(rebirthService, requirementService, messageService);
        this.awakeningMenu = new AwakeningMenu(awakeningService, playerService, messageService);
        this.eventMenu = new EventMenu(eventService, messageService);
        eventService.registerPortalZone(zoneIntersectionService, eventMenu);
        this.questService = new QuestService(requirementService, configModule.getQuestConfig());
        requirementService.registerCompletedListener(
                new QuestRequirementCompletedListener(questService, rewardService, requirementService));
        statService.registerEnrichingProvider(new StatRewardEnrichingProvider(() ->
                configModule.getQuestConfig().get().getBranches().stream()
                        .flatMap(branch -> branch.getQuests().stream())
                        .collect(Collectors.toSet())
        ));

        this.questMenu = new QuestMenu(questService, requirementService, rewardService, messageService);
        messageService.registerListener(new ClaimQuestPayloadListener(questService, questMenu));
        Bukkit.getScheduler().runTaskTimer(plugin, battlePassService::resetAllQuests, 0, 1200);

        this.rankMenu = new RankMenu(rankService, requirementService, messageService);

        this.battlePassMenu = new BattlePassMenu(requirementService, battlePassService, donateService, configModule.getBattlePassConfig());
        battlePassMenu.registerTooltipProvider(new GameObjectTooltipProvider(gameObjectService));
        requirementService.registerCompletedListener(new BattlePassRequirementCompletedListener(configModule.getBattlePassConfig(), configModule.getVipConfig()));

        this.questHudProvider = new QuestHudProvider(questService, requirementService);
        this.hudService.registerDataProvider(
                QuestHudPayload.KEY, player -> questHudProvider.snapshot(player));
        Bukkit.getScheduler().runTaskTimer(plugin, () -> hudService.updateHud(), 0, 20);
        this.teleportWorldMenu = new TeleportWorldMenu(worldService, messageService);
        this.glossaryService.registerDetailsProvider(new LootBoxDetailsProvider(lootBoxService, worldService));
        this.glossaryMenu = new GlossaryMenu(gameObjectService, worldService, messageService, this.glossaryService);
        this.guideMenu = new GuideMenu(configModule.getGuideConfig(), guideProgressService, messageService);
        this.remoteMenu = new RemoteMenu();

        requirementService.registerHandler(goToPointRequirementHandler);
        requirementService.registerHandler(talkWithNpcRequirementHandler);
        requirementService.registerHandler(new ResourceRequirementHandler(gameObjectService));
        requirementService.registerHandler(new CollectResourceRequirementHandler(gameObjectService) {{
            addDelegate(QuestRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new RebirthRequirementHandler());
        requirementService.registerHandler(new WorldRequirementHandler(worldService));
        requirementService.registerHandler(new RebornRequirementHandler(){{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new TeleportToWorldRequirementHandler(worldService) {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new JoinEventRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new OpenLootBoxRequirementHandler(lootBoxService) {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new AwakeObjectRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new BuyShopProductRequirementHandler(shopService) {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new CompleteQuestRequirementHandler(questService) {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new LogInRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new UseItemRequirementHandler(gameObjectService) {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new PlayTimeRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
            addDelegate(RankRequirementContext.HANDLER);
        }});

        configModule.getWadaConfigModule().getNpcCustomizer().setGlobalViewProvider((player, view, npc) -> {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            SimulatorPlayerSettings settings = simulatorPlayer.getSettings();
            if ((settings.isHideDecorativeNpc() || settings.isDisableNpcModel()) && npc.getBoolean("decorative")) {
                view.invisible(true);
            }
            if (settings.isDisableNpcModel()) {
                view.modelResourcePath(null);
            }
        });

        this.donateCustomizer = new SimulatorDonateCustomizer();
    }

    @Override
    public void postInit() {
        this.playerFactory = getPlayerFactory();
        this.playerInitializer = getPlayerInitializer();
        playerInitializer.addKeyBindings(
                KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x16) // U
                        .description(SimulatorI18n.of(SimulatorI18n.MENU_KEYBIND_MECHANICS))
                        .onPlayerPressed((player, _) -> WadaAddons.get().getMenuManager().getTutorialMenu().openArchive(player))
                        .build(),
                KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x24) // J
                        .description(SimulatorI18n.of(SimulatorI18n.MENU_KEYBIND_GLOSSARY))
                        .onPlayerPressed((player, _) -> glossaryMenu.open(player.getBungeePlayer()))
                        .build(),
                KeyBinding.builder()
                        .category(playerInitializer.getBindCategory())
                        .defaultKey(0x17) // I
                        .description(SimulatorI18n.of(SimulatorI18n.MENU_KEYBIND_DONATE))
                        .onPlayerPressed((player, _) -> WadaAddons.get().getMenuManager().getDonateMenu().open(player))
                        .build()
        );

        enrichRewards(configModule.getRebirthConfig(), config -> config.getLevels().values());
        enrichRewards(configModule.getRebirthConfig(), config -> config.getTalentNodes().values());
        enrichRewards(configModule.getGuideConfig(), GuideConfig::getStages);
        enrichRewards(configModule.getQuestConfig(), config -> config.getBranches().stream()
                .flatMap(branch -> branch.getQuests().stream())
                .toList());

        IInvoiceService invoiceService = CoreApi.get().getService(IInvoiceService.class);

        IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
        donateMenu.setBalanceProvider(new SimulatorBalanceProvider(donateService, invoiceService));
        donateCustomizer.addCustomizer(new DiscountDonateCustomizer(donateService));
        donateCustomizer.addCustomizer(new BundleAvailabilityDonateCustomizer(donateService));
        donateMenu.setDonateCustomizer(donateCustomizer);

        shopService.init(configModule.getShopConfig().get());
        registerRemoteMenuEntries();
        worldService.assignEntitiesMetadata();
    }

    private void registerRemoteMenuEntries() {
        remoteMenu.register(new RemoteMenu.RemoteMenuEntry(
                "rebirth",
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_REBIRTH_TITLE),
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_REBIRTH_SUBTITLE),
                rebirthMenu::open));

        remoteMenu.register(new RemoteMenu.RemoteMenuEntry(
                "event-registration",
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_EVENT_TITLE),
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_EVENT_SUBTITLE),
                _ -> !eventService.getEventIds().isEmpty() || !eventService.getActiveEvents().isEmpty(),
                eventMenu::open));

        remoteMenu.register(new RemoteMenu.RemoteMenuEntry(
                "loot-boxes",
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_LOOT_BOXES_TITLE),
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_LOOT_BOXES_SUBTITLE),
                simulatorPlayer -> {
                    Map<String, List<ServerLootBox>> lootBoxesByCurrency = lootBoxService.getLootBoxes().stream()
                            .collect(Collectors.groupingBy(LootBox::getCurrency, LinkedHashMap::new, Collectors.toList()));
                    if (lootBoxesByCurrency.isEmpty()) {
                        return;
                    }

                    List<RemoteMenu.RemoteMenuEntry> lootBoxTypeEntries = new ArrayList<>();
                    for (Map.Entry<String, List<ServerLootBox>> lootBoxType : lootBoxesByCurrency.entrySet()) {
                        String currency = lootBoxType.getKey();
                        List<ServerLootBox> lootBoxes = lootBoxType.getValue();
                        lootBoxTypeEntries.add(new RemoteMenu.RemoteMenuEntry(
                                "loot-box-type-%s".formatted(currency),
                                currency,
                                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_LOOT_BOXES_OPEN_FOR, currency),
                                target -> remoteMenu.openSubmenu(target, SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_LOOT_BOXES_TITLE), lootBoxes.stream()
                                        .map(lootBox -> new RemoteMenu.RemoteMenuEntry(
                                                "loot-box-%s".formatted(lootBox.getId()),
                                                lootBox.getId(),
                                                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_LOOT_BOX_OPEN),
                                                inner -> lootBoxMenu.open(inner, lootBox)))
                                        .toList())));
                    }

                    remoteMenu.openSubmenu(simulatorPlayer, SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_LOOT_BOXES_TYPES_TITLE), lootBoxTypeEntries);
                }));

        remoteMenu.register(new RemoteMenu.RemoteMenuEntry(
                "shop",
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_SHOP_TITLE),
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_SHOP_SUBTITLE),
                _ -> !shopService.getShops().isEmpty(),
                simulatorPlayer -> {
                    Collection<Shop> shops = shopService.getShops();
                    if (shops.size() == 1) {
                        shopMenu.open(simulatorPlayer, shops.iterator().next());
                        return;
                    }

                    remoteMenu.openSubmenu(simulatorPlayer, SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_SHOP_LIST_TITLE), shops.stream()
                            .map(shop -> new RemoteMenu.RemoteMenuEntry(
                                    "shop-%s".formatted(shop.getId()),
                                    shop.getDisplayName(),
                                    SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_SHOP_OPEN),
                                    inner -> shopMenu.open(inner, shop)))
                            .toList());
                }));

        remoteMenu.register(new RemoteMenu.RemoteMenuEntry(
                "awakening",
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_AWAKENING_TITLE),
                SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_AWAKENING_SUBTITLE),
                _ -> !configModule.getAwakeningConfig().get().getMachines().isEmpty(),
                simulatorPlayer -> {
                    Set<AwakeningMachine> machines = configModule.getAwakeningConfig().get().getMachines();
                    if (machines.size() == 1) {
                        awakeningMenu.open(simulatorPlayer, machines.iterator().next().getId());
                        return;
                    }

                    remoteMenu.openSubmenu(simulatorPlayer, SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_AWAKENING_TITLE), machines.stream()
                            .map(machine -> new RemoteMenu.RemoteMenuEntry(
                                    "awakening-%s".formatted(machine.getId()),
                                    machine.getId(),
                                    SimulatorI18n.of(SimulatorI18n.MENU_REMOTE_AWAKENING_OPEN),
                                    inner -> awakeningMenu.open(inner, machine.getId())))
                            .toList());
                }));
    }

    @Override
    public void init() {
        IRealmService realmService = IRealmService.get();
        new RealmInitializer(realmService, configModule.getRealmConfig());
        super.init();
        realmService.getCurrentRealmInfo().setStatus(RealmStatus.WAITING_FOR_PLAYERS);
    }

}
