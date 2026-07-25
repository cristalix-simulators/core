package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.lootbox.adapter.DonateCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.adapter.GameResourceCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.adapter.LootBoxCurrencyAdapter;
import dev.matswuuu.simulator.lootbox.config.LootBoxConfig;
import dev.matswuuu.simulator.lootbox.config.LootBoxDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class LootBoxService {

    private final Map<Long, ServerLootBox> lootBoxes = new Long2ObjectOpenHashMap<>();
    private final Map<String, LootBoxCurrencyAdapter> currencyAdapters = new HashMap<>();

    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final ConfigSupplier<LootBoxConfig> lootBoxConfig;

    public LootBoxService(SimulatorWorldService worldService,
                          GameObjectService gameObjectService,
                          ConfigSupplier<LootBoxConfig> lootBoxConfig) {
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.lootBoxConfig = lootBoxConfig;

        init(lootBoxConfig.get());
        lootBoxConfig.onReload(this::clean, this::init);
    }

    private void init(LootBoxConfig config) {
        for (LootBoxDefinition lootBoxDefinition : config.getLootBoxes()) {
            LootBoxCurrencyAdapter currencyAdapter = currencyAdapters.get(lootBoxDefinition.getCurrency());
            if (currencyAdapter != null) {
                lootBoxDefinition.getSettings().setCurrencyEmoji(currencyAdapter.getEmoji());
            }

            initializeLootBox(lootBoxDefinition);
        }
    }

    private void clean(LootBoxConfig config) {
        for (ServerLootBox lootBox : lootBoxes.values()) {
            lootBox.getEntity().remove();
        }
        lootBoxes.clear();
    }

    public void registerCurrencyAdapter(LootBoxCurrencyAdapter adapter) {
        String currency = adapter.getCurrency();
        currencyAdapters.put(currency, adapter);

        for (LootBoxDefinition lootBoxDefinition : lootBoxConfig.get().getLootBoxes()) {
            if (lootBoxDefinition.getCurrency().equals(currency)) {
                lootBoxDefinition.getSettings().setCurrencyEmoji(adapter.getEmoji());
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

    private void initializeLootBox(LootBoxDefinition lootBoxDefinition) {
        Location location = worldService.requireLocation(lootBoxDefinition.getLocation());

        Block block = location.getBlock();
        block.setType(Material.BARRIER);

        ArmorStand entity = location.getWorld().spawn(location, ArmorStand.class);
        entity.setInvulnerable(true);
        entity.setCanMove(false);
        entity.setCanTick(false);
        entity.setSmall(true);
        entity.setVisible(false);
        entity.setHelmet(lootBoxDefinition.getItemDisplay().getItem());

        WorldText worldText = (WorldText) Wada.get().getWorldObjectManager().findObjectByKey(lootBoxDefinition.getTextKey());
        if (worldText == null) {
            throw new IllegalStateException("No world text found for key: %s".formatted(lootBoxDefinition.getTextKey()));
        }

        ServerLootBox lootBox = new ServerLootBox();
        lootBox.setId(lootBoxDefinition.getId());
        lootBox.setCurrency(lootBoxDefinition.getCurrency());
        lootBox.setPrice(lootBoxDefinition.getPrice());
        lootBox.setRewards(lootBoxDefinition.getRewards().stream()
                .map(definition -> new LootBoxReward(gameObjectService.create(definition.getGameObjectId()), definition.getProbability()))
                .collect(Collectors.toSet()));
        lootBox.setTotalRewardsCount(lootBox.getRewards().size());
        lootBox.setSettings(lootBoxDefinition.getSettings());
        lootBox.setEntity(entity);
        lootBoxes.put(block.getBlockKey(), lootBox);

        worldText.setTextProvider(player -> {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            String currency = lootBox.getCurrency();
            LootBoxCurrencyAdapter adapter = requireCurrencyAdapter(currency);
            String emoji = adapter.getEmoji();
            double discount = adapter.getDiscount(simulatorPlayer);
            BigNumber price = lootBox.getLowestPrice();
            return worldText.getText()
                    .replace("%price%", NumberUtils.formatPrice(emoji, price, discount));
        });
    }

    public Optional<LootBox> getLootBox(Block block) {
        return Optional.ofNullable(lootBoxes.get(block.getBlockKey()));
    }

}
