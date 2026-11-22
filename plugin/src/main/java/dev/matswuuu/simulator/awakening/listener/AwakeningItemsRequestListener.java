package dev.matswuuu.simulator.awakening.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.awakening.Awakened;
import dev.matswuuu.simulator.awakening.AwakeningMenuPayload;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class AwakeningItemsRequestListener implements PayloadListener<AwakeningMenuPayload> {

    private static final int PAGE_SIZE = 75;

    private final AwakeningService awakeningService;
    private final MessageService messageService;

    public AwakeningItemsRequestListener(AwakeningService awakeningService, MessageService messageService) {
        this.awakeningService = awakeningService;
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
        response.setProbabilities(getProbabilities(payload.getMachineId(), page));
        messageService.send(player, AwakeningMenuPayload.RESPONSE_ITEMS, response);
    }

    private Map<UUID, Double> getProbabilities(String machineId, List<IdentifiableGameObject> page) {
        Map<UUID, Double> probabilities = new HashMap<>();
        if (machineId == null) {
            return probabilities;
        }

        Optional<AwakeningMachine> machine = awakeningService.getMachine(machineId);
        if (machine.isEmpty()) {
            return probabilities;
        }

        for (IdentifiableGameObject item : page) {
            if (item instanceof Awakened awakened) {
                probabilities.put(item.getId(), awakeningService.getAwakeningProbability(awakened, machine.get()));
            }
        }
        return probabilities;
    }

    @SuppressWarnings("unchecked")
    private List<IdentifiableGameObject> getCategoryItems(SimulatorPlayer simulatorPlayer, String category) {
        Class<? extends GameObject> subclass = GameObject.REGISTRY.getSubclass(category);
        return (List<IdentifiableGameObject>) simulatorPlayer.getInventory().getItems(subclass);
    }

}
