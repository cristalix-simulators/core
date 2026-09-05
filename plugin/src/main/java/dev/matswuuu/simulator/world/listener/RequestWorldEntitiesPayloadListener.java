package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.simulator.world.payload.RequestWorldEntitiesPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RequestWorldEntitiesPayloadListener implements PayloadListener<RequestWorldEntitiesPayload> {

    private final SimulatorWorldService worldService;
    private final MessageService messageService;
    private final ConfigSupplier<WorldConfig> worldConfig;

    public RequestWorldEntitiesPayloadListener(SimulatorWorldService worldService,
                                               MessageService messageService,
                                               ConfigSupplier<WorldConfig> worldConfig) {
        this.worldService = worldService;
        this.messageService = messageService;
        this.worldConfig = worldConfig;
    }

    @Override
    public @NotNull String getChannel() {
        return RequestWorldEntitiesPayload.REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestWorldEntitiesPayload payload) {
        var response = new RequestWorldEntitiesPayload(payload.getWorldId());
        worldService.getWorld(payload.getWorldId())
                .ifPresent(world -> response.setEntities(getEntityGroups(world)));

        messageService.send(player, RequestWorldEntitiesPayload.RESPONSE, response);
    }

    private Map<String, List<WorldEntity>> getEntityGroups(SimulatorWorld simulatorWorld) {
        Map<String, String> entityGroups = worldConfig.get().getEntityGroups();
        return simulatorWorld.getEntityMetadata().stream()
                .collect(Collectors.groupingBy(entity ->
                        entityGroups.get(WorldEntity.REGISTRY.getSubtype(entity.getClass()))));
    }

}