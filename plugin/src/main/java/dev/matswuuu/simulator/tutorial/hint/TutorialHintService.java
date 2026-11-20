package dev.matswuuu.simulator.tutorial.hint;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.tutorial.ShowTutorialHintPayload;
import dev.matswuuu.simulator.tutorial.hint.resolver.HintTargetResolver;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Tells the client which hint of a registered client-side tutorial hint handler to show.
 */
public class TutorialHintService {

    private final Set<HintTargetResolver<?>> hintResolvers = new HashSet<>();
    private final MessageService messageService;

    public TutorialHintService(MessageService messageService) {
        this.messageService = messageService;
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

    @SuppressWarnings({"unchecked"})
    public <T extends Hint> Collection<? extends HintData> resolveData(World world, T hint) {
        HintTargetResolver<T> hintTargetResolver = (HintTargetResolver<T>) requireTargetResolver(hint);
        Collection<? extends HintData> hints = hintTargetResolver.resolveTargets(world, hint);
        for (HintData data : hints) {
            String type = HintData.REGISTRY.getSubtype(data.getClass());
            if (type == null) {
                // The client resolves the data class by this type, so without it the payload cannot be read there
                throw new IllegalStateException("HintData subtype is not registered. dataClass=%s".formatted(data.getClass()));
            }
            data.setType(type);
            data.setHandlerId(hint.getHandlerId());
            data.setText(hint.getText());
        }
        return hints;
    }

    /**
     * Shows the hint targets available in the player's current world.
     *
     * @return the data sent to the client, to be passed to {@link #hideHint(SimulatorPlayer, Collection)}
     */
    public Collection<? extends HintData> showHint(SimulatorPlayer simulatorPlayer, Hint hint) {
        Player player = simulatorPlayer.getPlayer();
        var data = resolveData(player.getWorld(), hint);
        if (!data.isEmpty()) {
            ShowTutorialHintPayload payload = new ShowTutorialHintPayload(data);
            messageService.send(player, ShowTutorialHintPayload.SHOW, payload);
        }
        return data;
    }

    /**
     * Hides hints previously returned by {@link #showHint(SimulatorPlayer, Hint)}. The data is not resolved again,
     * since it may differ once the player has changed world.
     */
    public void hideHint(SimulatorPlayer simulatorPlayer, Collection<? extends HintData> data) {
        if (data.isEmpty()) return;
        ShowTutorialHintPayload payload = new ShowTutorialHintPayload(data);
        messageService.send(simulatorPlayer.getPlayer(), ShowTutorialHintPayload.REMOVE, payload);
    }

}
