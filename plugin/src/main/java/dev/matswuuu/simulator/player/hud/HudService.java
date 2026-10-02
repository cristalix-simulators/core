package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.ShowHudInfoPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.*;
import java.util.function.Function;

@Slf4j
public class HudService {

    private final Map<UUID, Cache> caches = new HashMap<>();
    private final Map<String, Function<SimulatorPlayer, ?>> providers = new HashMap<>();
    private final MessageService messageService;

    public HudService(MessageService messageService) {
        this.messageService = messageService;
    }

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void registerDataProvider(String id, Function<T, ?> provider) {
        providers.put(id, simulatorPlayer -> provider.apply((T) simulatorPlayer));
    }

    public void updateHud() {
        Set<UUID> onlineIds = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (!simulatorPlayer.isModsLoaded()) continue;

            onlineIds.add(simulatorPlayer.getId());
            updateHud(simulatorPlayer);
        }
        caches.keySet().retainAll(onlineIds);
    }

    private void updateHud(SimulatorPlayer simulatorPlayer) {
        Map<String, Object> data = collect(providers, simulatorPlayer);

        Cache cache = new Cache(data);
        Cache existing = caches.get(simulatorPlayer.getId());

        if (!cache.equals(existing)) {
            caches.put(simulatorPlayer.getId(), cache);

            var payload = new UpdateHudPayload(data);
            messageService.send(simulatorPlayer.getPlayer(), "sim:update-hud", payload);
        }
    }

    /**
     * Applies every provider to one player, isolating a provider that throws.
     *
     * <p>Without that isolation, one provider that throws on the shared 20-tick poll aborts the whole
     * player loop: no provider's value reaches any player that tick, the offline-player cleanup in
     * {@link #updateHud()} never runs, and Bukkit logs the stack trace once a second indefinitely.
     * {@code QuestHudProvider#snapshot} is the live example — it is handed {@code RequirementData} by
     * {@code RequirementService}, and a quest config row that omits {@code BigNumberRequirement#value} or
     * sets it to zero reaches {@code BigNumber#divide}, which throws on a zero divisor and dereferences a
     * null target outright.
     *
     * <p>A failed provider's key is simply absent from the returned map, so that HUD is not sent this tick.
     * The alternative — carrying its previous value forward — is worse, because the map is diffed against
     * the previous snapshot to decide whether anything changed, and a value held over from a snapshot the
     * provider can no longer produce is indistinguishable from a real one.
     *
     * <p>Catches {@link RuntimeException}, not {@code Exception}: a provider is a lambda supplied by a
     * feature module, and {@code Function#apply} declares no checked exception, so there is nothing else to
     * catch. {@link Error} is deliberately not caught either — swallowing an {@code OutOfMemoryError} or a
     * {@code NoClassDefFoundError} into a log line would hide a broken runtime.
     */
    static Map<String, Object> collect(Map<String, Function<SimulatorPlayer, ?>> providers,
                                       SimulatorPlayer simulatorPlayer) {
        Map<String, Object> data = new HashMap<>();
        for (var e : providers.entrySet()) {
            Object o;
            try {
                o = e.getValue().apply(simulatorPlayer);
            } catch (RuntimeException ex) {
                log.error("HUD provider failed. providerId={}, playerId={}", e.getKey(), simulatorPlayer.getId(), ex);
                continue;
            }
            data.put(e.getKey(), o);
        }
        return data;
    }

    public void setHudInfo(SimulatorPlayer simulatorPlayer,
                           Display display,
                           String text,
                           Duration lifetime,
                           Object... args) {
        var payload = new ShowHudInfoPayload();
        payload.setDisplay(display);
        payload.setLifetime(lifetime);
        payload.setText(NotificationService.format(text, args));
        messageService.send(simulatorPlayer.getPlayer(), "sim:show-hud", payload);
    }

    public void setHudInfo(SimulatorPlayer simulatorPlayer,
                           Display display,
                           String text,
                           Object... args) {
        setHudInfo(simulatorPlayer, display, text, Duration.ZERO, args);
    }

    public void removeHudInfo(SimulatorPlayer simulatorPlayer) {
        setHudInfo(simulatorPlayer, null, "", Duration.ofSeconds(-1));
    }

    private record Cache(Map<String, Object> data) {

    }

}
