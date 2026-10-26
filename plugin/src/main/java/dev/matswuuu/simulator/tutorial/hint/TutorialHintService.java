package dev.matswuuu.simulator.tutorial.hint;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.tutorial.ShowTutorialHintPayload;
import dev.matswuuu.simulator.tutorial.hint.resolver.HintTargetResolver;
import dev.matswuuu.simulator.util.JsonTypeUtils;
import org.bukkit.entity.Player;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationConfig;

import java.util.*;

/**
 * Tells the client which hint of a registered client-side tutorial hint handler to show.
 */
public class TutorialHintService {

    private final Set<HintTargetResolver<?>> hintResolvers = new HashSet<>();
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    public TutorialHintService(MessageService messageService,
                               ObjectMapper objectMapper) {
        this.messageService = messageService;
        this.objectMapper = objectMapper;

        SerializationConfig config = objectMapper.serializationConfig();
    }

    public void registerTargetResolver(HintTargetResolver<?> resolver) {
        hintResolvers.add(resolver);
    }

    public HintTargetResolver<?> requireTargetResolver(Hint hint) {
        return hintResolvers.stream()
                .filter(resolver -> resolver.supports(hint))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No HintTargetResolver found for: %s".formatted(hint.getClass())));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public HintData resolveData(Hint hint) {
        HintTargetResolver hintTargetResolver = requireTargetResolver(hint);
        HintData data = hintTargetResolver.resolveTarget(hint);
        data.setType(JsonTypeUtils.requireTypeName(objectMapper, hint));
        data.setHandlerId(hint.getHandlerId());
        data.setText(hint.getText());
        return data;
    }

    public void showHint(SimulatorPlayer simulatorPlayer, Hint hint) {
        Player player = simulatorPlayer.getPlayer();
        HintData data = resolveData(hint);
        ShowTutorialHintPayload payload = new ShowTutorialHintPayload(data);
        messageService.send(player, ShowTutorialHintPayload.SHOW, payload);
    }

    public void hideHint(SimulatorPlayer simulatorPlayer, Hint hint) {
        Player player = simulatorPlayer.getPlayer();
        HintData data = resolveData(hint);
        ShowTutorialHintPayload payload = new ShowTutorialHintPayload(data);
        messageService.send(player, ShowTutorialHintPayload.REMOVE, payload);
    }

}
