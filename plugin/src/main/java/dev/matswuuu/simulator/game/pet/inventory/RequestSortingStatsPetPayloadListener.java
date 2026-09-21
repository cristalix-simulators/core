package dev.matswuuu.simulator.game.pet.inventory;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.player.inventory.SortingStatsRequestPayload;
import dev.matswuuu.simulator.player.inventory.SortingStatsResponsePayload;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class RequestSortingStatsPetPayloadListener
        implements PayloadListener<SortingStatsRequestPayload> {

    private final GameObjectService gameObjectService;
    private final MessageService messageService;

    public RequestSortingStatsPetPayloadListener(GameObjectService gameObjectService,
                                                MessageService messageService) {
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return SortingStatsRequestPayload.REQUEST_CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull SortingStatsRequestPayload payload) {
        if (!"pet".equals(payload.getPageId())) return;

        List<StatRange<?>> stats = gameObjectService.getAllDefinitions(PetDefinition.class).stream()
                .map(PetDefinition::getStats)
                .map(StatRangeSet::getStats)
                .flatMap(Set::stream)
                .collect(Collectors.toMap(StatRange::getName, Function.identity(), (a, _) -> a, LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparing(StatRange::getName))
                .collect(Collectors.toList());
        messageService.send(player, SortingStatsRequestPayload.RESPONSE_CHANNEL, new SortingStatsResponsePayload(stats));
    }

}
