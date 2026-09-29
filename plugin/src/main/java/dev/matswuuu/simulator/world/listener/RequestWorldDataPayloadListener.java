package dev.matswuuu.simulator.world.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.context.WorldRequirementContext;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.simulator.world.payload.RequestWorldDataPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RequestWorldDataPayloadListener implements PayloadListener<RequestWorldDataPayload> {

    private final SimulatorWorldService worldService;
    private final RequirementService requirementService;
    private final MessageService messageService;
    private final ConfigSupplier<WorldConfig> worldConfig;

    public RequestWorldDataPayloadListener(SimulatorWorldService worldService,
                                           RequirementService requirementService,
                                           MessageService messageService,
                                           ConfigSupplier<WorldConfig> worldConfig) {
        this.worldService = worldService;
        this.requirementService = requirementService;
        this.messageService = messageService;
        this.worldConfig = worldConfig;
    }

    @Override
    public @NotNull String getChannel() {
        return RequestWorldDataPayload.REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestWorldDataPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorWorld simulatorWorld = worldService.requireWorld(payload.getWorldId());

        var response = new RequestWorldDataPayload(payload.getWorldId());
        if (worldService.isAvailable(simulatorPlayer, simulatorWorld)) {
            response.setEntities(getEntityGroups(simulatorWorld));
        } else {
            WorldRequirementContext context = new WorldRequirementContext(simulatorPlayer, simulatorWorld);
            List<Description> requirements = simulatorWorld.getRequirements().stream()
                    .map(requirement -> requirementService.getDescription(context, requirement))
                    .toList();
            response.setRequirements(requirements);
        }

        messageService.send(player, RequestWorldDataPayload.RESPONSE, response);
    }

    private Map<String, List<WorldEntity>> getEntityGroups(SimulatorWorld simulatorWorld) {
        Map<String, String> entityGroups = worldConfig.get().getEntityGroups();
        return simulatorWorld.getEntityMetadata().stream()
                .collect(Collectors.groupingBy(entity ->
                        entityGroups.get(WorldEntity.REGISTRY.getSubtype(entity.getClass()))));
    }

}