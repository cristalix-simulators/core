package dev.matswuuu.simulator.player.hud;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.ItemPickupPayload;
import dev.matswuuu.simulator.player.ShowHudInfoPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.WorldItemPickupPayload;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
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

    /**
     * Registers the source of one HUD value for one player.
     *
     * <p>The returned value is kept by reference as the previous-value cache that
     * {@code sim:update-hud} is diffed against, so <b>a provider must not hand back a mutable object
     * aliased into live game state</b>: the cached value would change underneath the comparison,
     * {@code equals} would see the same object against itself, report no change, and the HUD would
     * freeze at whatever it first displayed. {@code BigNumber} is immutable, so
     * {@code requireResource(..).getValue()} is safe to return as is.
     *
     * <p>Returning {@code null}, or throwing, means "no value this tick" - see
     * {@link #collect(Map, SimulatorPlayer)}. Prefer a formatted {@code String} where the client only
     * renders text; a {@code BigNumber} is compared by value, so it no longer forces a resend, but it
     * still ships its mantissa/exponent pair and leaves the formatting to the client.
     */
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

        Map<String, Object> toUpdate;
        if (existing == null) {
            toUpdate = data;
        } else {
            toUpdate = new HashMap<>();
            data.forEach((key, value) -> {
                if (existing.shouldUpdate(key, value)) {
                    toUpdate.put(key, value);
                }
            });
        }

        caches.put(simulatorPlayer.getId(), cache);

        if (!toUpdate.isEmpty()) {
            var payload = new UpdateHudPayload(toUpdate);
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
     *
     * <p>A provider that <em>answers</em> {@code null} is skipped exactly as one that throws, and for the
     * same reason: the value would otherwise be cached as the previous one and go out on the wire, where it
     * arrives at the client updater as {@code null} for a type it is about to dereference. Keeping the key
     * out of the snapshot instead means {@code Cache#shouldUpdate} can never be handed a null cached
     * value, which is what used to abort the whole poll: the {@code NullPointerException} escaped
     * {@code updateHud}, so no provider reached any player after this one that tick and
     * {@code caches.keySet().retainAll(onlineIds)} never ran. Unlike the catch above, this is not logged:
     * unlike an exception it is not exceptional, and the poll runs once a second per player, so a warn line
     * here would drown the log for a condition the client already absorbs by keeping its last snapshot.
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
            if (o == null) {
                continue;
            }
            data.put(e.getKey(), o);
        }
        return data;
    }

    public void setHudInfo(SimulatorPlayer simulatorPlayer,
                           String id,
                           Display display,
                           String text,
                           Duration lifetime,
                           Object... args) {
        var payload = new ShowHudInfoPayload();
        payload.setId(id);
        payload.setDisplay(display);
        payload.setLifetime(lifetime);
        payload.setText(NotificationService.format(text, args));
        messageService.send(simulatorPlayer.getPlayer(), "sim:show-hud", payload);
    }

    public void setHudInfo(SimulatorPlayer simulatorPlayer,
                           String id,
                           Display display,
                           String text,
                           Object... args) {
        setHudInfo(simulatorPlayer, id, display, text, Duration.ZERO, args);
    }

    public void removeHudInfo(SimulatorPlayer simulatorPlayer) {
        setHudInfo(simulatorPlayer, null, null, "", Duration.ofSeconds(-1));
    }

    /**
     * Plays the incoming item animation flying into the inventory bind button.
     * Pickups sharing {@code key} are merged into one stack until it starts flying.
     */
    public void showItemPickup(SimulatorPlayer simulatorPlayer,
                               String key,
                               GameObject item,
                               BigNumber amount) {
        Player player = simulatorPlayer.getPlayer();
        if (player == null) return;

        ItemPickupPayload payload = new ItemPickupPayload(key, item, amount);
        messageService.send(player, ItemPickupPayload.CHANNEL, payload);
    }

    /**
     * Shows the item with its amount at the world location for a moment, visible only to this player.
     */
    public void showWorldItemPickup(SimulatorPlayer simulatorPlayer,
                                    Location location,
                                    GameObject item,
                                    BigNumber amount) {
        Player player = simulatorPlayer.getPlayer();
        var payload = new WorldItemPickupPayload(MessageUtils.toArray(location), item, amount);
        messageService.send(player, WorldItemPickupPayload.CHANNEL, payload);
    }

    private record Cache(Map<String, Object> data) {

        /**
         * {@link Objects#equals}, not {@code data.get(key).equals(value)}: a provider that answered
         * {@code null} once would leave a null here and the receiver - never the argument - is what the
         * old spelling dereferenced, so the poll threw instead of diffing. {@link #collect} now keeps
         * nulls out of the snapshot entirely; this is the second line of defence for the same trap.
         */
        public boolean shouldUpdate(String key, Object value) {
            return !Objects.equals(data.get(key), value);
        }

    }

}
