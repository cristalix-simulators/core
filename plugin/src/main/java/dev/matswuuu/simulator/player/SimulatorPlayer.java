package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.achievement.PlayerAchievementStore;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.game.perk.Perk;
import dev.matswuuu.simulator.game.pet.PetPlayer;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.ResourcePlayer;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxStore;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.quest.PlayerQuestStore;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.rebirth.RebornPlayer;
import dev.matswuuu.simulator.shop.PlayerShopStore;
import dev.matswuuu.simulator.reward.RewardTarget;
import dev.matswuuu.simulator.stat.*;
import dev.matswuuu.simulator.world.*;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Data;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

@Data
public abstract class SimulatorPlayer implements
        GamePlayer,
        StatHolder,
        RebornPlayer,
        ResourcePlayer,
        AuraPlayer,
        PetPlayer,
        RewardTarget {

    protected final UUID id;
    protected SimulatorPlayerInventory inventory;
    protected SimulatorPlayerSettings settings;
    protected Map<String, Integer> purchasedDonate = new HashMap<>();
    protected Map<String, BigNumber> statistics = new HashMap<>();
    protected UUID activeAuraId;
    protected Set<UUID> activePetIds = new LinkedHashSet<>();
    protected PlayerLootBoxStore lootBoxStore = new PlayerLootBoxStore();
    protected PlayerRebirthStore rebirthStore = new PlayerRebirthStore();
    protected PlayerQuestStore questStore = new PlayerQuestStore();
    protected PlayerShopStore shopStore = new PlayerShopStore();
    protected PlayerBattlePassStore battlePassStore = new PlayerBattlePassStore();
    protected GuideState guideState = new GuideState();
    protected PlayerAchievementStore achievementStore = new PlayerAchievementStore();
    protected long vipEndTime;
    protected long lastJoinTime = System.currentTimeMillis();

    private Map<String, Boolean> modStates = new HashMap<>();
    private SimulatorWorld currentWorld;
    private Map<String, Integer> fakeBalance = new HashMap<>();

    private Map<String, Stat> stats = new HashMap<>();
    private Set<StatProvider> statProviders = new HashSet<>();
    private Set<StatRecalculatedListener<SimulatorPlayer>> statRecalculatedListeners = new HashSet<>();
    private Map<String, BigNumber> statValueCache = new Object2ObjectOpenHashMap<>();
    private StatNormalizer statNormalizer = (stat, _) -> new BigNumber(stat.getValue());

    private Map<UUID, CustomWorldData> worldDataMap = new HashMap<>();
    private boolean decorativeBlocksHidden;
    private transient boolean worldEffectsSuppressed;
    private Set<Perk> perks = new HashSet<>();
    @Getter(AccessLevel.NONE)
    @ToString.Exclude
    private transient ResourceGainListener resourceGainListener;

    protected SimulatorPlayer(UUID id) {
        this.id = id;
        this.inventory = createInventory();
        this.settings = createSettings();

        registerStatProvider(() -> {
            Aura aura = getActiveAura().orElse(null);
            return aura == null ? Collections.emptySet() : aura.getRawStats();
        });
        registerStatProvider(() ->
            getActivePets().stream()
                    .flatMap(pet -> pet.getStats().stream())
                    .toList()
        );
    }

    public static <T extends SimulatorPlayer> T get(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        return player == null ? null : player.getBungeePlayer();
    }

    public abstract SimulatorPlayerInventory createInventory();

    public abstract SimulatorPlayerSettings createSettings();

    public abstract SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument();

    @Override
    public UUID getId() {
        return id;
    }

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayerSettings> T getSettings() {
        return (T) settings;
    }

    @Override
    public void registerStat(Stat stat) {
        String statName = stat.getName();
        if (stats.containsKey(statName)) {
            throw new IllegalStateException("Stat %s is already registered".formatted(statName));
        }
        stats.put(statName, stat);
    }

    @Override
    public void registerStatProvider(StatProvider statProvider) {
        statProviders.add(statProvider);
        invalidateStatCache();
    }

    public void registerStatRecalculatedListener(StatRecalculatedListener<SimulatorPlayer> listener) {
        statRecalculatedListeners.add(listener);
    }

    public void invalidateStatCache() {
        invalidateStatCache(Set.copyOf(statValueCache.keySet()));
    }

    public void invalidateStatCache(Collection<String> statNames) {
        for (String name : statNames) {
            statValueCache.remove(name);
            getStatValue(name);
        }
    }

    public boolean isStatRegistered(String statName) {
        return stats.containsKey(statName);
    }

    @Override
    public BigNumber getStatValue(String statName) {
        BigNumber cached = statValueCache.get(statName);
        if (cached != null) {
            return cached;
        }

        Stat baseStat = stats.get(statName);
        if (baseStat == null) {
            throw new IllegalStateException("Stat '%s' is not registered".formatted(statName));
        }

        double result = baseStat.getValue();
        for (StatProvider statProvider : statProviders) {
            for (Stat providerStat : statProvider.getStats()) {
                if (baseStat.canMerge(providerStat)) {
                    result += providerStat.getValue();
                }
            }
        }

        BigNumber value = statNormalizer.getNormalizedValue(baseStat, new BigNumber(result));
        statValueCache.put(statName, value);

        statRecalculatedListeners.forEach(listener -> listener.onRecalculated(this, baseStat, value));

        return value;
    }

    public BigNumber getStatValue(String statName, BigNumber defaultValue) {
        return isStatRegistered(statName) ? getStatValue(statName) : defaultValue;
    }

    @Override
    public int getRebirth() {
        return rebirthStore.getRebirth();
    }

    @Override
    public int getRebirthPoints() {
        return rebirthStore.getRebirthPoints();
    }

    public void setRebirth(int rebirth) {
        rebirthStore.setRebirth(rebirth);
    }

    public void setRebirthPoints(int rebirthPoints) {
        rebirthStore.setRebirthPoints(rebirthPoints);
    }

    @Override
    public List<Aura> getAuras() {
        return getInventory().getItems(Aura.class);
    }

    @Override
    public Optional<Aura> getActiveAura() {
        return getAura(activeAuraId);
    }

    @Override
    public void setActiveAura(Aura activeAura) {
        this.activeAuraId = activeAura == null ? null : activeAura.getId();
        invalidateStatCache();
    }

    @Override
    public List<Pet> getPets() {
        return getInventory().getItems(Pet.class);
    }

    @Override
    public List<Pet> getActivePets() {
        return activePetIds.stream()
                .map(this::getPet)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<GameResource> getResource(String name) {
        return inventory.getItem(name);
    }

    @Override
    public GameResource addResource(GameResource resource) {
        BigNumber amount = resource.getValue();
        SimulatorPlayerInventory.AddResult result = inventory.addItem(resource);
        GameResource stored = requireResource(resource.getName());
        if (result == SimulatorPlayerInventory.AddResult.SUCCESS) {
            notifyResourceGain(resource.getName(), amount);
        }
        return stored;
    }

    @Override
    public GameResource addResource(String name, BigNumber value) {
        GameResource resource = ResourcePlayer.super.addResource(name, value);
        notifyResourceGain(name, value);
        return resource;
    }

    void notifyResourceGain(String name, BigNumber amount) {
        if (resourceGainListener != null && amount.greaterThan(BigNumber.ZERO)) {
            resourceGainListener.onResourceGain(this, name, amount);
        }
    }

    public boolean hasPerk(String perkName) {
        return getPerks().stream().anyMatch(perk -> perk.getName().equals(perkName));
    }

    public void incrementStatistic(String key, BigNumber amount) {
        statistics.merge(key, amount, BigNumber::add);
    }

    public BigNumber getStatistic(String key) {
        return statistics.getOrDefault(key, BigNumber.ZERO);
    }

    public boolean isVip() {
        return vipEndTime >= System.currentTimeMillis();
    }

    @Override
    public Optional<CustomWorldData> getWorldData(UUID worldId) {
        return Optional.ofNullable(worldDataMap.get(worldId));
    }

    public CustomWorldData getOrAddWorldData(UUID worldId) {
        CustomWorldData worldData = worldDataMap.get(worldId);
        if (worldData == null) {
            worldData = new CustomWorldData();
            addWorldData(worldId, worldData);
        }
        return worldData;
    }

    public void addWorldData(UUID worldId, CustomWorldData worldData) {
        worldDataMap.put(worldId, worldData);
    }

    public boolean isModsLoaded() {
        return modStates.entrySet().stream().allMatch(Map.Entry::getValue);
    }

    @FunctionalInterface
    public interface ResourceGainListener {

        void onResourceGain(SimulatorPlayer player, String resourceName, BigNumber amount);

    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof SimulatorPlayer that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

}
