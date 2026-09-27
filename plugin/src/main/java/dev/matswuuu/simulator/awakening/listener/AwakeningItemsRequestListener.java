package dev.matswuuu.simulator.awakening.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.awakening.AwakeningMenuPayload;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.*;

public class AwakeningItemsRequestListener implements PayloadListener<AwakeningMenuPayload> {

    private static final int PAGE_SIZE = 75;

    private final MessageService messageService;

    public AwakeningItemsRequestListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AwakeningMenuPayload.REQUEST_ITEMS;
    }

    @Override
    public void onMessage(@NotNull Player player, AwakeningMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String category = payload.getCategory();
        int offset = payload.getOffset();

        List<IdentifiableGameObject> allItems = getCategoryItems(simulatorPlayer, category);
        List<IdentifiableGameObject> page = LazyLoadingUtils.getBatch(allItems, PAGE_SIZE, offset);

        Map<String, Integer> totalCount = new HashMap<>();
        totalCount.put(category, allItems.size());

        Map<String, List<IdentifiableGameObject>> items = new HashMap<>();
        items.put(category, page);

        var response = new AwakeningMenuPayload();
        response.setTotalCount(totalCount);
        response.setItems(items);
        messageService.send(player, AwakeningMenuPayload.RESPONSE_ITEMS, response);
    }

    @SuppressWarnings("unchecked")
    private List<IdentifiableGameObject> getCategoryItems(SimulatorPlayer simulatorPlayer, String category) {
        Class<? extends GameObject> subclass = GameObject.REGISTRY.getSubclass(category);
        return (List<IdentifiableGameObject>) simulatorPlayer.getInventory().getItems(subclass);
    }

}
