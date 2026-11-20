package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class RequestInventoryModalItemsPayloadListener implements PayloadListener<InventoryModalItemsPayload> {

    private static final int BATCH_SIZE = 75;

    private final MessageService messageService;
    private final ConfigSupplier<InventoryConfig> inventoryConfig;
    private final List<InventoryLoadFilter> filters = new ArrayList<>();

    public RequestInventoryModalItemsPayloadListener(MessageService messageService,
                                                     ConfigSupplier<InventoryConfig> inventoryConfig) {
        this.messageService = messageService;
        this.inventoryConfig = inventoryConfig;
        registerFilter(new TypeInventoryLoadFilter());
    }

    public void registerFilter(InventoryLoadFilter filter) {
        filters.add(filter);
    }

    @Override
    public @NotNull String getChannel() {
        return InventoryModalItemsPayload.REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull InventoryModalItemsPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        InventoryLoadStrategy strategy = payload.getLoadStrategy();
        int offset = payload.getOffset();

        List<GameObject> items = getItems(simulatorPlayer, strategy);

        var response = new InventoryModalItemsPayload();
        response.setOffset(offset);
        response.setLoadStrategy(strategy);
        response.setTotalCount(items.size());
        response.setItems(LazyLoadingUtils.getBatch(items, BATCH_SIZE, Math.max(offset, 0)));
        messageService.send(player, InventoryModalItemsPayload.RESPONSE_CHANNEL, response);
    }

    private List<GameObject> getItems(SimulatorPlayer simulatorPlayer, InventoryLoadStrategy strategy) {
        Set<String> hidden = inventoryConfig.get().getHiddenObjects();
        Predicate<GameObject> filter = createFilter(strategy == null ? InventoryLoadStrategy.all() : strategy);
        List<GameObject> items = simulatorPlayer.getInventory().getItems().values().stream()
                .filter(item -> !hidden.contains(item.getName()))
                .filter(RequestInventoryModalItemsPayloadListener::hasQuantity)
                .filter(filter)
                .toList();
        return InventorySortingService.sort(items, null, null, simulatorPlayer);
    }

    private Predicate<GameObject> createFilter(InventoryLoadStrategy strategy) {
        Predicate<GameObject> combined = item -> true;
        for (InventoryLoadFilter filter : filters) {
            combined = combined.and(filter.create(strategy));
        }
        return combined;
    }

    private static boolean hasQuantity(GameObject item) {
        if (!(item instanceof CountableItem countableItem)) {
            return true;
        }
        BigNumber quantity = countableItem.getQuantity();
        return quantity == null || quantity.greaterThanOrEqual(1);
    }

}
