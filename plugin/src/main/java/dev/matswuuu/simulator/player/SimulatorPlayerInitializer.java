package dev.matswuuu.simulator.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.BattlePassService;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.booster.handler.GlobalStatBoosterHandler;
import dev.matswuuu.simulator.booster.handler.LocalStatBoosterHandler;
import dev.matswuuu.simulator.chat.ChatService;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import dev.matswuuu.simulator.rank.RankService;
import dev.matswuuu.simulator.notification.GameNotificationService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.queue.QueueTransferKeys;
import dev.matswuuu.simulator.quest.QuestData;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.reward.config.PerkReward;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.rebirth.RebirthService;
import dev.matswuuu.simulator.rebirth.talent.TalentService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.restart.RestartConstants;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.Stats;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.vip.VipService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.keybinding.data.KeyBinding;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.EntityPlayer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.*;

@Slf4j
public abstract class SimulatorPlayerInitializer<T extends SimulatorPlayer> {

    private final List<KeyBinding> keyBindings = new ArrayList<>();
    @Getter
    private final String bindCategory;

    protected final SimulatorWorldService worldService;
    protected final SimulatorPlayerService<?> playerService;
    protected final ResourcePackService resourcePackService;
    protected final StatService statService;
    protected final GameObjectService gameObjectService;
    protected final AuraService auraService;
    protected final PetService petService;
    protected final PerkService perkService;
    protected final EventService eventService;
    protected final PlayerSettingsService settingsService;
    protected final GameNotificationService notificationService;
    protected final VisualObjectService visualObjectService;
    protected final ConfigSupplier<GameResourceConfig> resourceConfig;
    protected final GuideService guideService;
    protected final BattlePassService battlePassService;
    protected final QuestService questService;
    protected final BoosterService boosterService;
    protected final RebirthService rebirthService;
    protected final TalentService talentService;
    protected final VipService vipService;
    protected final ChatService chatService;
    protected final LeaderboardService leaderboardService;
    protected final RankService rankService;

    protected SimulatorPlayerInitializer(String bindCategory,
                                         SimulatorWorldService worldService,
                                         SimulatorPlayerService<?> playerService,
                                         ResourcePackService resourcePackService,
                                         StatService statService,
                                         GameObjectService gameObjectService,
                                         AuraService auraService,
                                         PetService petService,
                                         PerkService perkService,
                                         EventService eventService,
                                         PlayerSettingsService settingsService,
                                         GameNotificationService notificationService,
                                         VisualObjectService visualObjectService,
                                         ConfigSupplier<GameResourceConfig> resourceConfig,
                                         GuideService guideService,
                                         BattlePassService battlePassService,
                                         QuestService questService,
                                         BoosterService boosterService,
                                         RebirthService rebirthService,
                                         TalentService talentService,
                                         VipService vipService,
                                         ChatService chatService,
                                         LeaderboardService leaderboardService,
                                         RankService rankService) {
        this.bindCategory = bindCategory;
        this.worldService = worldService;
        this.playerService = playerService;
        this.resourcePackService = resourcePackService;
        this.statService = statService;
        this.gameObjectService = gameObjectService;
        this.auraService = auraService;
        this.petService = petService;
        this.perkService = perkService;
        this.eventService = eventService;
        this.settingsService = settingsService;
        this.notificationService = notificationService;
        this.visualObjectService = visualObjectService;
        this.resourceConfig = resourceConfig;
        this.guideService = guideService;
        this.battlePassService = battlePassService;
        this.questService = questService;
        this.boosterService = boosterService;
        this.rebirthService = rebirthService;
        this.talentService = talentService;
        this.vipService = vipService;
        this.chatService = chatService;
        this.leaderboardService = leaderboardService;
        this.rankService = rankService;
    }

    public void addKeyBindings(KeyBinding... keyBindings) {
        this.keyBindings.addAll(Arrays.asList(keyBindings));
    }

    private void registerBoosterProviders(SimulatorPlayer simulatorPlayer) {
        boosterService.getBoosterHandler(GlobalStatBoosterHandler.class)
                .ifPresent(handler -> handler.registerProvider(simulatorPlayer));
        boosterService.getBoosterHandler(LocalStatBoosterHandler.class)
                .ifPresent(handler -> handler.registerProvider(simulatorPlayer));
    }

    public void initializeData(T simulatorPlayer) {
        perkService.initializePerks(simulatorPlayer);
        playerService.initializeInventory(simulatorPlayer);
        eventService.givePoints(simulatorPlayer);
        statService.registerStats(simulatorPlayer);

        Map<String, Double> initialResources = resourceConfig.get().getInitialResources();
        for (GameResourceDefinition definition : gameObjectService.getAllDefinitions(GameResourceDefinition.class)) {
            String resourceName = definition.getName();
            if (simulatorPlayer.getResource(resourceName).isEmpty()) {
                GameResource resource = gameObjectService.create(definition);
                resource.setValue(new BigNumber(initialResources.getOrDefault(resourceName, 0D)));
                simulatorPlayer.addResource(resource);
            }
        }

        for (GameObject gameObject : simulatorPlayer.getInventory().getItems().values()) {
            gameObjectService.normalize(gameObject);
        }

        rebirthService.registerStatProvider(simulatorPlayer);
        talentService.registerStatProvider(simulatorPlayer);
        rankService.registerStatProvider(simulatorPlayer);

        battlePassService.resetPlayerQuests(simulatorPlayer);
        questService.normalizeQuests(simulatorPlayer);
        questService.registerStatProvider(simulatorPlayer);
        restoreQuestPerks(simulatorPlayer);
        registerBoosterProviders(simulatorPlayer);
    }

    private void restoreQuestPerks(SimulatorPlayer simulatorPlayer) {
        for (QuestData quest : simulatorPlayer.getQuestStore().getQuests().values()) {
            try {
                if (quest.getRewards() == null || !questService.isCompleted(simulatorPlayer, quest)) {
                    continue;
                }
                for (Reward reward : quest.getRewards()) {
                    if (reward instanceof PerkReward perkReward
                            && perkService.grant(simulatorPlayer, perkReward.getName())) {
                        log.info("Restored a perk of a finished quest. playerId={}, questId={}, perk={}",
                                simulatorPlayer.getId(), quest.getId(), perkReward.getName());
                    }
                }
            } catch (RuntimeException e) {
                log.warn("Could not restore the perks of a quest. playerId={}, questId={}",
                        simulatorPlayer.getId(), quest.getId(), e);
            }
        }
    }

    public void initializePlayer(T simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        playerService.initializeBaseStats(simulatorPlayer);
        player.setGameMode(GameMode.ADVENTURE);

        EntityPlayer entityPlayer = PlayerUtils.getPlayer(player);
        entityPlayer.checkMove = false;

        if (!teleportFromQueue(simulatorPlayer)) {
            worldService.teleport(simulatorPlayer, worldService.getStartingWorld());
        }
        resourcePackService.setResourcePack(player);

        simulatorPlayer.getActiveAura()
                .ifPresent(activeAura -> auraService.setSelected(simulatorPlayer, activeAura, true));
        simulatorPlayer.getActivePets()
                .forEach(activePet -> petService.setSelected(simulatorPlayer, activePet, true));

        boosterService.applyActiveBoosters(player);
        if (simulatorPlayer.isVip()) {
            vipService.initVip(simulatorPlayer);
        }

        if (simulatorPlayer.isStatRegistered(Stats.SPEED)) {
            simulatorPlayer.invalidateStatCache(Set.of(Stats.SPEED));
        }

        Wada.get().getKeyBindingManager().add(player, keyBindings);
        leaderboardService.updateSelfLeaderboards(player);
    }

    public void initializeMods(T simulatorPlayer) {
        if (!simulatorPlayer.isModsLoaded()) return;

        visualObjectService.refreshVisualObjects(simulatorPlayer);
        settingsService.applySettings(simulatorPlayer, simulatorPlayer.getSettings());
        notificationService.sendPending(simulatorPlayer);
        guideService.showCurrentStage(simulatorPlayer);
        chatService.sendJoinMessage(simulatorPlayer);
    }

    public void destroy(T simulatorPlayer) {
        boosterService.getBoosterHandler(GlobalStatBoosterHandler.class)
                .ifPresent(handler -> handler.invalidateProvider(simulatorPlayer));
        boosterService.getBoosterHandler(LocalStatBoosterHandler.class)
                .ifPresent(handler -> handler.invalidateProvider(simulatorPlayer));
        guideService.removePlayer(simulatorPlayer);
        simulatorPlayer.setLastJoinTime(System.currentTimeMillis());
    }

    private boolean teleportFromQueue(T simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        String queueFlag = PlayerUtils.getProfileProperty(player, QueueTransferKeys.QUEUE_KEY);
        String locationKey = PlayerUtils.getProfileProperty(player, RestartConstants.LOCATION);
        if (queueFlag == null || queueFlag.isBlank() || locationKey == null || locationKey.isBlank()) {
            return false;
        }

        String[] parts = locationKey.split(";", 6);
        if (parts.length < 6) {
            return false;
        }

        return worldService.getWorld(parts[0]).map(simulatorWorld -> {
            try {
                Location location = new Location(
                        simulatorWorld.getMap().getWorld(),
                        Double.parseDouble(parts[1]),
                        Double.parseDouble(parts[2]),
                        Double.parseDouble(parts[3]),
                        Float.parseFloat(parts[4]),
                        Float.parseFloat(parts[5]));
                worldService.teleport(simulatorPlayer, simulatorWorld);
                player.teleport(location);
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }).orElse(false);
    }

}
