package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.requirement.config.OpenLootBoxRequirement;
import dev.matswuuu.simulator.lootbox.adapter.LootBoxCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import dev.matswuuu.simulator.lootbox.config.LootBoxRewardDefinition;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.util.RandomUtils;
import dev.matswuuu.simulator.util.SoundUtils;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.BukkitItemDisplay;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplay;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
public class LootBoxService {

    private final Map<Long, ServerLootBox> lootBoxes = new Long2ObjectOpenHashMap<>();
    private final Map<String, LootBoxCurrencyAdapter> currencyAdapters = new HashMap<>();

    private final SimulatorWorldService worldService;
    @SuppressWarnings("rawtypes")
    private final SimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;
    private final RequirementService requirementService;
    private final VisualObjectService visualObjectService;

    public LootBoxService(SimulatorWorldService worldService,
                          SimulatorPlayerService<?> playerService,
                          GameObjectService gameObjectService,
                          ConfigSupplier<LootBoxConfig> lootBoxConfig,
                          RequirementService requirementService,
                          VisualObjectService visualObjectService) {
        this.worldService = worldService;
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
        this.requirementService = requirementService;
        this.visualObjectService = visualObjectService;

        init(lootBoxConfig.get());
        lootBoxConfig.onReload(this::clean, this::init);
    }

    private void init(LootBoxConfig config) {
        for (LootBoxDefinition lootBoxDefinition : config.getLootBoxes()) {
            LootBox lootBox = initializeLootBox(lootBoxDefinition);

            LootBoxCurrencyAdapter currencyAdapter = currencyAdapters.get(lootBoxDefinition.getCurrency());
            if (currencyAdapter != null) {
                currencyAdapter.onLootBoxAdded(lootBox);
                lootBoxDefinition.getSettings().setCurrencyEmoji(currencyAdapter.getEmoji());
            }
        }
    }

    private void clean(LootBoxConfig config) {
        for (ServerLootBox lootBox : lootBoxes.values()) {
            removeDisplay(lootBox);

            LootBoxCurrencyAdapter currencyAdapter = currencyAdapters.get(lootBox.getCurrency());
            if (currencyAdapter != null) {
                currencyAdapter.onLootBoxRemoved(lootBox);
            }
        }
        lootBoxes.clear();
    }

    public void registerCurrencyAdapter(LootBoxCurrencyAdapter adapter) {
        String currency = adapter.getCurrency();
        currencyAdapters.put(currency, adapter);

        for (ServerLootBox lootBox : lootBoxes.values()) {
            if (lootBox.getCurrency().equals(currency)) {
                adapter.onLootBoxAdded(lootBox);
                lootBox.getSettings().setCurrencyEmoji(adapter.getEmoji());
            }
        }
    }

    public void unregisterCurrencyAdapter(String currency) {
        currencyAdapters.remove(currency);
    }

    public LootBoxCurrencyAdapter requireCurrencyAdapter(String currency) {
        LootBoxCurrencyAdapter adapter = currencyAdapters.get(currency);
        if (adapter == null) {
            throw new IllegalStateException("No currency adapter registered for: " + currency);
        }
        return adapter;
    }

    private ServerLootBox initializeLootBox(LootBoxDefinition lootBoxDefinition) {
        Location location = worldService.requireLocation(lootBoxDefinition.getLocation());

        Block block = location.getBlock();
        block.setType(Material.BARRIER);

        WorldText worldText = (WorldText) Wada.get().getWorldObjectManager().findObjectByKey(lootBoxDefinition.getTextKey());
        if (worldText == null) {
            throw new IllegalStateException("No world text found for key: %s".formatted(lootBoxDefinition.getTextKey()));
        }

        ServerLootBox lootBox = new ServerLootBox();
        lootBox.setId(lootBoxDefinition.getId());
        lootBox.setCurrency(lootBoxDefinition.getCurrency());
        lootBox.setKeyCurrency(lootBoxDefinition.getKeyCurrency());
        if (lootBox.getKeyCurrency() != null) {
            requireResourceDefinition(lootBox.getKeyCurrency());
        }
        lootBoxDefinition.getHeaderResources().forEach(this::requireResourceDefinition);
        lootBox.setHeaderResources(lootBoxDefinition.getHeaderResources());
        lootBox.setPrice(lootBoxDefinition.getPrice());
        lootBox.setRewards(lootBoxDefinition.getRewards().stream()
                .map(definition -> new ServerLootBoxReward(
                        rewardDefinition(definition),
                        definition.getProbability(),
                        definition.getQuantity(),
                        definition.getOnDropSound()
                ))
                .collect(Collectors.toSet()));
        lootBox.setTotalRewardsCount(lootBox.getRewards().size());
        lootBox.setSettings(lootBoxDefinition.getSettings());
        lootBox.setLocation(location);
        spawnDisplay(lootBox, lootBoxDefinition.getDisplay());
        lootBoxes.put(block.getBlockKey(), lootBox);

        worldText.setTextProvider(player -> {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            String currency = lootBox.getCurrency();
            LootBoxCurrencyAdapter adapter = requireCurrencyAdapter(currency);
            String emoji = adapter.getEmoji();
            double discount = adapter.getDiscount(simulatorPlayer);
            BigNumber price = lootBox.getLowestPrice();
            String text = worldText.getText();
            String formattedPrice = NumberUtils.formatPrice(emoji, price, discount);
            if (text.startsWith("i18n.")) {
                return SimulatorI18n.of(text, formattedPrice);
            }
            return text.replace("%price%", formattedPrice);
        });

        return lootBox;
    }

    /**
     * Definitions with a rarity of their own go to the client as they are, everything else as a plain item.
     */
    private GameObjectDefinition<?> rewardDefinition(LootBoxRewardDefinition reward) {
        GameObjectDefinition<?> definition = gameObjectService.requireDefinition(reward.getGameObjectId());
        if (definition instanceof HasRarityDefinition) {
            return definition;
        }
        return new LootBoxItemDefinition(definition.getName(), definition.getDisplayName(),
                definition.getDescription(), definition.getDisplay(), reward.getRarity());
    }

    private GameResourceDefinition requireResourceDefinition(String name) {
        return gameObjectService.requireDefinition(name);
    }

    private void spawnDisplay(ServerLootBox lootBox, Display display) {
        Location location = lootBox.getLocation();
        if (display instanceof BukkitItemDisplay itemDisplay) {
            ArmorStand entity = location.getWorld().spawn(location, ArmorStand.class);
            entity.setInvulnerable(true);
            entity.setCanMove(false);
            entity.setCanTick(false);
            entity.setSmall(true);
            entity.setVisible(false);
            entity.setHelmet(itemDisplay.getItem());
            lootBox.setEntity(entity);
            return;
        }

        WorldDisplay worldDisplay = new WorldDisplay(location);
        worldDisplay.setModelDisplay(display);
        visualObjectService.addVisualObjects(worldDisplay);
        lootBox.setWorldDisplay(worldDisplay);
    }

    private void removeDisplay(ServerLootBox lootBox) {
        Entity entity = lootBox.getEntity();
        if (entity != null) {
            entity.remove();
        }
        WorldDisplay worldDisplay = lootBox.getWorldDisplay();
        if (worldDisplay != null) {
            visualObjectService.removeVisualObjects(worldDisplay);
        }
    }

    public Optional<ServerLootBox> getLootBox(Block block) {
        return Optional.ofNullable(lootBoxes.get(block.getBlockKey()));
    }

    public Optional<ServerLootBox> getLootBox(String id) {
        return lootBoxes.values().stream()
                .filter(lootBox -> lootBox.getId().equals(id))
                .findFirst();
    }

    public Collection<ServerLootBox> getLootBoxes() {
        return lootBoxes.values();
    }

    public Set<SpeedRollOption.RollSpeed> getAvailableSpeeds(SimulatorPlayer simulatorPlayer) {
        Map<String, Integer> purchasedDonate = simulatorPlayer.getPurchasedDonate();
        Set<SpeedRollOption.RollSpeed> speeds = new HashSet<>();
        speeds.add(SpeedRollOption.RollSpeed.DEFAULT);
        if (purchasedDonate.containsKey(LootBoxConfig.FAST_OPEN_ID)) {
            speeds.add(SpeedRollOption.RollSpeed.FAST);
        }
        if (purchasedDonate.containsKey(LootBoxConfig.AUTO_OPEN_ID)) {
            speeds.add(SpeedRollOption.RollSpeed.AUTO);
        }
        return speeds;
    }

    public Set<Integer> getAvailableCounts(SimulatorPlayer simulatorPlayer) {
        Map<String, Integer> purchasedDonate = simulatorPlayer.getPurchasedDonate();
        Set<Integer> counts = new HashSet<>();
        counts.add(1);
        if (purchasedDonate.containsKey(LootBoxConfig.X3_OPEN_ID)) {
            counts.add(3);
        }
        if (purchasedDonate.containsKey(LootBoxConfig.X5_OPEN_ID)) {
            counts.add(5);
        }
        return counts;
    }

    public CompletableFuture<PlayerLootBoxData> getPlayerData(SimulatorPlayer simulatorPlayer,
                                                              LootBox lootBox) {
        PlayerLootBoxStore lootBoxStore = simulatorPlayer.getLootBoxStore();
        String lootBoxId = lootBox.getId();
        LootBoxCurrencyAdapter currencyAdapter = requireCurrencyAdapter(lootBox.getCurrency());

        PlayerLootBoxData playerData = new PlayerLootBoxData();
        playerData.setAvailableSpeeds(getAvailableSpeeds(simulatorPlayer));
        playerData.setAvailableCounts(getAvailableCounts(simulatorPlayer));
        playerData.setDroppedRewards(lootBoxStore.getDroppedRewards(lootBoxId));
        playerData.setBannedRewards(lootBoxStore.getBannedRewards(lootBoxId));
        playerData.setDiscount(currencyAdapter.getDiscount(simulatorPlayer));
        if (lootBox.getKeyCurrency() != null) {
            playerData.setKeys(simulatorPlayer.requireResource(lootBox.getKeyCurrency()).getValue());
            playerData.setKeyEmoji(requireResourceDefinition(lootBox.getKeyCurrency()).getTextDisplay().getText());
        }
        playerData.setHeaderBalances(((ServerLootBox) lootBox).getHeaderResources().stream()
                .map(name -> new LootBoxHeaderBalance(requireResourceDefinition(name).getTextDisplay().getText(),
                        simulatorPlayer.requireResource(name).getValue()))
                .toList());

        return currencyAdapter.getBalance(simulatorPlayer)
                .thenApply(balance -> {
                    playerData.setBalance(balance);
                    return playerData;
                });
    }

    public CompletableFuture<List<ServerLootBoxReward>> roll(SimulatorPlayer simulatorPlayer,
                                                             LootBox lootBox,
                                                             int count,
                                                             SpeedRollOption.RollSpeed speed,
                                                             boolean withKey) {
        if (!getAvailableCounts(simulatorPlayer).contains(count)) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Player used count %s which he does not have".formatted(count)));
        }
        if (!getAvailableSpeeds(simulatorPlayer).contains(speed)) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Player used roll speed %s which he does not have".formatted(speed)));
        }

        var picker = new WeightedRandomPicker<>(lootBox.getRewards(), LootBoxReward::getProbability);
        @SuppressWarnings("unchecked")
        List<ServerLootBoxReward> rolled = (List<ServerLootBoxReward>) picker.pick(count);

        // Check for inventory limits
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        Map<String, Integer> counts = rolled.stream()
                .collect(Collectors.groupingBy(
                        reward -> reward.getDefinition().getName(),
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)
                ));
        for (var e : counts.entrySet()) {
            String type = e.getKey();
            if (playerInventory.isUnlimitedType(type)) {
                continue;
            }

            String section = playerInventory.getSection(type);
            int inventoryLimit = playerInventory.getLimit(type);
            long inventoryCount = playerInventory.countItem(section, type);
            if (inventoryCount + e.getValue() > inventoryLimit) {
                return CompletableFuture.failedFuture(new MenuException(SimulatorI18n.of(SimulatorI18n.COMMON_INVENTORY_FULL)));
            }
        }

        CompletableFuture<Void> payment = withKey
                ? payWithKeys(simulatorPlayer, lootBox, count)
                : payWithCurrency(simulatorPlayer, lootBox, count);

        return payment.thenApply(ignored -> {
            List<String> ids = rolled.stream().map(r -> r.getDefinition().getName()).toList();
            PlayerLootBoxStore lootBoxStore = simulatorPlayer.getLootBoxStore();
            lootBoxStore.getDroppedRewards().putAll(lootBox.getId(), ids);

            log.info("Player '{}' opened loot box '{}' (count={}, speed={}, withKey={}) and got rewards: {}",
                    simulatorPlayer.getId(), lootBox.getId(), count, speed, withKey, String.join(", ", ids));

            requirementService.callListeners(
                    simulatorPlayer,
                    OpenLootBoxRequirement.class,
                    new RequirementListener.Context(Map.of(
                            OpenLootBoxRequirement.OPENED_LOOT_BOX_ID, lootBox.getId(),
                            OpenLootBoxRequirement.COUNT, new BigNumber(count)
                    ))
            );

            SoundUtils.play(simulatorPlayer.getPlayer(), RandomUtils.choice(rolled).getOnDropSound());

            return rolled;
        });
    }

    private CompletableFuture<Void> payWithKeys(SimulatorPlayer simulatorPlayer, LootBox lootBox, int count) {
        String keyCurrency = lootBox.getKeyCurrency();
        if (keyCurrency == null) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Loot box %s has no key".formatted(lootBox.getId())));
        }

        BigNumber keys = new BigNumber(count);
        if (simulatorPlayer.requireResource(keyCurrency).getValue().lessThan(keys)) {
            return CompletableFuture.failedFuture(new MenuException(SimulatorI18n.of(SimulatorI18n.COMMON_INSUFFICIENT_FUNDS)));
        }

        simulatorPlayer.subtractResource(keyCurrency, keys);
        return CompletableFuture.completedFuture(null);
    }

    private CompletableFuture<Void> payWithCurrency(SimulatorPlayer simulatorPlayer, LootBox lootBox, int count) {
        LootBoxCurrencyAdapter currencyAdapter = requireCurrencyAdapter(lootBox.getCurrency());
        double discount = currencyAdapter.getDiscount(simulatorPlayer);
        BigNumber price = lootBox.getPrice(count, discount);

        return currencyAdapter.getBalance(simulatorPlayer).thenCompose(balance -> {
            if (balance.lessThan(price)) {
                return CompletableFuture.failedFuture(new MenuException(SimulatorI18n.of(SimulatorI18n.COMMON_INSUFFICIENT_FUNDS)));
            }

            return currencyAdapter.deduct(simulatorPlayer, lootBox, count).thenAccept(unboxResult -> {
                if (!unboxResult.isSuccess()) {
                    // The adapter's own wording, not a generic one: for a donate box the payment is
                    // the invoice's, and the player confirmed this very price in the modal, so a
                    // refusal here has to say which of them the server declined.
                    throw new MenuException(unboxResult.getErrorMessage());
                }
            });
        });
    }

    @SuppressWarnings("unchecked")
    public void giveRewards(SimulatorPlayer simulatorPlayer,
                            LootBox lootBox,
                            List<? extends LootBoxReward> rewards) {
        PlayerLootBoxStore lootBoxStore = simulatorPlayer.getLootBoxStore();
        Set<String> bannedRewards = lootBoxStore.getBannedRewards(lootBox.getId());

        for (LootBoxReward reward : rewards) {
            String name = reward.getDefinition().getName();
            if (bannedRewards.contains(name)) continue;
            GameObject object = gameObjectService.create(name, simulatorPlayer);
            if (object instanceof CountableItem countableItem) {
                countableItem.setQuantity(reward.getQuantity());
            }
            playerService.addItem(simulatorPlayer, object);
        }
    }

}
