package dev.matswuuu.simulator.event.player.listener;

import dev.matswuuu.message.event.ModLoadedEvent;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

@SuppressWarnings({"unchecked", "rawtypes"})
public class ModLoadedEventListener implements Listener {

    private final EventPlayerInitializer eventPlayerInitializer;

    public ModLoadedEventListener(EventPlayerInitializer<?> eventPlayerInitializer) {
        this.eventPlayerInitializer = eventPlayerInitializer;
    }

    @EventHandler
    public void onEvent(ModLoadedEvent event) {
        Player player = event.getPlayer();
        EventPlayer eventPlayer = player.getBungeePlayer();
        eventPlayerInitializer.initializeMods(eventPlayer);
    }

}
