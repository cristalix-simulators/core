package dev.matswuuu.simulator.booster;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.booster.event.BoosterEndPayload;
import dev.matswuuu.simulator.booster.event.BoosterExtendPayload;
import dev.matswuuu.simulator.booster.event.BoosterStartPayload;
import dev.matswuuu.simulator.booster.event.BoosterStopPayload;
import dev.matswuuu.simulator.booster.event.PlayerBuyBoosterPayload;
import dev.matswuuu.simulator.booster.event.PlayerRewardForBoosterThxPayload;
import dev.matswuuu.simulator.booster.event.PlayerThxBoosterPayload;
import dev.matswuuu.simulator.booster.handler.BoosterHandler;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.booster.data.BoosterSettings;
import gg.cristalix.wada.transfer.ModTransfer;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.tab.ITabService;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class BoosterService {

    private final Set<BoosterHandler> boosterHandlers = new HashSet<>();
    private final Map<String, Booster> runningBoosters = new HashMap<>();
    private final Map<String, gg.cristalix.wada.component.booster.data.Booster> wadaBoosters = new HashMap<>();
    private final Map<String, CompletableFuture<gg.cristalix.wada.component.booster.data.Booster>> pendingWadaBuilds = new HashMap<>();
    private final ISocketClient socketClient;
    private final ITabService tabService;
    @Setter
    private BoosterThxHandler<?> boosterThxHandler;

    public BoosterService(ISocketClient socketClient,
                          ITabService tabService) {
        this.socketClient = socketClient;
        this.tabService = tabService;
    }

    public void registerBoosterHandler(BoosterHandler boosterHandler) {
        boosterHandlers.add(boosterHandler);
    }

    public <H extends BoosterHandler> Optional<H> getBoosterHandler(Class<H> handlerClass) {
        return boosterHandlers.stream()
                .filter(handlerClass::isInstance)
                .map(handlerClass::cast)
                .findFirst();
    }

    public Collection<Booster> getRunningBoosters() {
        return runningBoosters.values();
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(BoosterStartPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build(),
                Capability.builder()
                        .className(BoosterEndPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build(),
                Capability.builder()
                        .className(BoosterExtendPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build(),
                Capability.builder()
                        .className(PlayerRewardForBoosterThxPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );

        socketClient.addListener(BoosterStartPayload.class, (_, payload) ->
                MinecraftServer.SERVER.postToMainThread(() ->
                        startBooster(payload.getBooster())
                )
        );

        socketClient.addListener(BoosterEndPayload.class, (_, payload) ->
                MinecraftServer.SERVER.postToMainThread(() ->
                    removeBooster(payload.getBooster())
                )
        );

        socketClient.addListener(BoosterExtendPayload.class, (_, payload) ->
                MinecraftServer.SERVER.postToMainThread(() ->
                    extendBooster(payload.getBooster())
                )
        );

        socketClient.addListener(PlayerRewardForBoosterThxPayload.class, (_, payload) -> {
            MinecraftServer.SERVER.postToMainThread(() -> {
                UUID thankedId = payload.getTarget();
                for (Booster booster : payload.getBoosters()) {
                    if (booster.isFinished()) continue;
                    if (!runningBoosters.containsKey(booster.getQueueId())) continue;
                    runningBoosters.put(booster.getQueueId(), booster);
                    refreshThankState(booster, Set.of(thankedId));
                    thx(booster, thankedId);
                }
            });
        });

        BoosterSettings settings = BoosterSettings.builder()
                .maxVisible(5)
                .build();
        Wada.get().getBoosterManager().setSettings(settings);
    }

    private void broadcastBoosterEnable(Collection<Player> players,
                                        gg.cristalix.wada.component.booster.data.Booster booster) {
        for (Player player : players) {
            new ModTransfer()
                    .writeByte(3)
                    .modify(booster::serialize)
                    .writeBoolean(booster.isThanking(player))
                    .send("w4:b12r:enable", player);
        }
    }

    /**
     * Mirrors the authoritative thank state of a simulator booster into its wada counterpart.
     *
     * <p>Wada decides per player whether the thank button may be pressed from
     * {@code thankedPlayers}, so that set has to follow {@link Booster#getThxPlayers()}
     * of the booster owned by the booster service.
     */
    private void mirrorThankState(gg.cristalix.wada.component.booster.data.Booster wadaBooster,
                                  Booster booster) {
        Set<UUID> thankedPlayers = wadaBooster.getThankedPlayers();
        thankedPlayers.clear();
        thankedPlayers.addAll(booster.getThxPlayers());
    }

    /**
     * Resends the booster to the given players so they re-evaluate their thank button.
     *
     * <p>The wada client can only show the thank button, it hides it locally right after the click
     * and never brings it back on its own. The only way to keep it in sync with the server guard is to
     * resend the whole booster with a fresh per-player thanking flag: {@code false} drops it from the
     * boosters the click would thank, {@code true} restores the button after a booster extension.
     */
    private void refreshThankState(Booster booster, Collection<UUID> playerIds) {
        gg.cristalix.wada.component.booster.data.Booster wadaBooster = wadaBoosters.get(booster.getQueueId());
        if (wadaBooster == null) return;

        mirrorThankState(wadaBooster, booster);
        broadcastBoosterEnable(resolveOnlinePlayers(playerIds), wadaBooster);
    }

    private void broadcastBoosterDisable(Collection<Player> players,
                                         gg.cristalix.wada.component.booster.data.Booster booster) {
        new ModTransfer()
                .writeByte(1)
                .writeUUID(booster.getUuid())
                .send("w4:b12r:disable", players);
    }

    public void startBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        socketClient.<PlayerBuyBoosterPayload>writeAndAwaitResponse(SimulatorPlugin.NAMESPACE, new PlayerBuyBoosterPayload(booster))
                .thenAccept(response -> {
                    if ("scheduled".equals(response.getResponse())) {
                        NotificationService.send(simulatorPlayer, new Notification()
                                .setMessage(SimulatorI18n.of(SimulatorI18n.BOOSTER_ADDED_TO_QUEUE, booster.getLocalizedName()))
                                .setStoreInHistory(true));
                    }
                })
                .exceptionally(e -> {
                    log.error("Failed to start booster {}", booster, e);
                    return null;
                });
    }

    public CompletableFuture<String> stopBooster(String queueId) {
        return socketClient.<BoosterStopPayload>writeAndAwaitResponse(SimulatorPlugin.NAMESPACE, new BoosterStopPayload(queueId))
                .thenApply(BoosterStopPayload::getResponse);
    }

    public void playerThx(SimulatorPlayer simulatorPlayer) {
        socketClient.write(SimulatorPlugin.NAMESPACE, new PlayerThxBoosterPayload(simulatorPlayer.getId()));
    }

    /**
     * Brings running boosters into effect for a player that just joined, without announcing them.
     *
     * <p>Join path stays O(active boosters): membership is checked per handler via
     * {@link BoosterHandler#isRelevant(UUID, Booster)} and the wada packet goes only to the
     * joining player. It never materializes {@link BoosterHandler#getPlayers(Booster)} sets of
     * all online players.
     */
    public void applyActiveBoosters(Player player) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) return;
        UUID playerId = simulatorPlayer.getId();

        for (Booster booster : runningBoosters.values()) {
            applyBoosterToJoiningPlayer(booster, player, simulatorPlayer, playerId);
        }
    }

    private void applyBoosterToJoiningPlayer(Booster booster, Player player,
                                             SimulatorPlayer simulatorPlayer, UUID playerId) {
        String queueId = booster.getQueueId();
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;
            if (!handler.isRelevant(playerId, booster)) continue;

            handler.applyBooster(simulatorPlayer, booster);
            sendWadaBoosterToPlayer(handler, booster, queueId, player);
        }
    }

    /**
     * Sends the cached wada booster to a single player, building it once on first use.
     *
     * <p>Concurrent joins share one in-flight {@link BoosterHandler#buildBooster(Booster)} future
     * per queue id instead of triggering a build each. The thank state is not re-mirrored here:
     * every mutation path (start, extend, thx reward) already mirrors it into the cached wada
     * booster, a join does not change it.
     */
    private void sendWadaBoosterToPlayer(BoosterHandler handler, Booster booster,
                                         String queueId, Player player) {
        gg.cristalix.wada.component.booster.data.Booster cached = wadaBoosters.get(queueId);
        if (cached != null) {
            broadcastBoosterEnable(List.of(player), cached);
            return;
        }

        CompletableFuture<gg.cristalix.wada.component.booster.data.Booster> pending = pendingWadaBuilds.get(queueId);
        if (pending == null) {
            pending = handler.buildBooster(booster);
            pendingWadaBuilds.put(queueId, pending);
            pending.whenComplete((wadaBooster, e) ->
                    MinecraftServer.SERVER.postToMainThread(() -> {
                        pendingWadaBuilds.remove(queueId);
                        if (e != null) {
                            log.error("Failed to build wada booster. queueId={}", queueId, e);
                        }
                    }));
        }

        UUID bukkitId = player.getUniqueId();
        pending.thenAccept(wadaBooster ->
                MinecraftServer.SERVER.postToMainThread(() -> {
                    Booster current = runningBoosters.get(queueId);
                    if (current == null) return;
                    gg.cristalix.wada.component.booster.data.Booster target = wadaBoosters.get(queueId);
                    if (target == null) {
                        mirrorThankState(wadaBooster, current);
                        wadaBooster.setTimestamp(current.getStartTime(), current.getEndTime());
                        wadaBoosters.put(queueId, wadaBooster);
                        target = wadaBooster;
                    }
                    Player online = Bukkit.getPlayer(bukkitId);
                    if (online == null) return;
                    broadcastBoosterEnable(List.of(online), target);
                }));
    }

    public void applyBooster(Booster booster, Collection<Player> players) {
        String queueId = booster.getQueueId();
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            List<Player> relevantPlayers = resolveRelevantPlayers(handler, booster, players);
            if (relevantPlayers.isEmpty()) continue;

            for (Player player : relevantPlayers) {
                handler.applyBooster(player.getBungeePlayer(), booster);
            }

            if (wadaBoosters.containsKey(queueId)) {
                mirrorThankState(wadaBoosters.get(queueId), booster);
                broadcastBoosterEnable(relevantPlayers, wadaBoosters.get(queueId));
            } else {
                handler.buildBooster(booster).thenAccept(wadaBooster -> {
                    mirrorThankState(wadaBooster, booster);
                    wadaBoosters.put(queueId, wadaBooster);
                    broadcastBoosterEnable(relevantPlayers, wadaBooster);
                });
            }
        }
    }

    private void announceBooster(Booster booster, Collection<Player> players) {
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            List<Player> relevantPlayers = resolveRelevantPlayers(handler, booster, players);
            if (relevantPlayers.isEmpty()) continue;
            handler.announceBooster(relevantPlayers, booster);
        }
    }

    public void startBooster(Booster booster) {
        Collection<Player> players = resolvePlayers(booster);
        runningBoosters.put(booster.getQueueId(), booster);
        applyBooster(booster, players);
        announceBooster(booster, players);
    }

    public void removeBooster(Booster booster) {
        String queueId = booster.getQueueId();
        runningBoosters.remove(queueId);
        gg.cristalix.wada.component.booster.data.Booster wadaBooster = wadaBoosters.remove(queueId);

        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            List<Player> players = resolveHandlerPlayers(handler, booster);
            if (wadaBooster != null) {
                broadcastBoosterDisable(players, wadaBooster);
            }
            for (Player player : players) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                if (simulatorPlayer == null) continue;
                handler.removeBooster(simulatorPlayer, booster);
            }
        }
    }

    public void extendBooster(Booster booster) {
        Booster oldBooster = runningBoosters.put(booster.getQueueId(), booster);
        if (oldBooster == null) return;

        String queueId = booster.getQueueId();
        gg.cristalix.wada.component.booster.data.Booster wadaBooster = wadaBoosters.get(queueId);

        long milliseconds = booster.getEndTime() - oldBooster.getEndTime();
        if (wadaBooster != null) {
            wadaBooster.setTimestamp(booster.getStartTime(), booster.getEndTime());
        }
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            List<Player> players = resolveHandlerPlayers(handler, booster);
            for (Player player : players) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                if (simulatorPlayer == null) continue;
                handler.extendBooster(simulatorPlayer, booster, milliseconds);
            }
            refreshThankState(booster, handler.getPlayers(booster));
        }
    }

    private List<Player> resolveRelevantPlayers(BoosterHandler handler, Booster booster, Collection<Player> players) {
        Collection<UUID> handlerPlayerIds = handler.getPlayers(booster);
        return players.stream()
                .filter(player -> {
                    SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                    return simulatorPlayer != null && handlerPlayerIds.contains(simulatorPlayer.getId());
                })
                .toList();
    }

    private List<Player> resolveHandlerPlayers(BoosterHandler handler, Booster booster) {
        return handler.getPlayers(booster).stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    private Collection<Player> resolveOnlinePlayers(Collection<UUID> playerIds) {
        return playerIds.stream()
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    private Collection<Player> resolvePlayers(Booster booster) {
        return boosterHandlers.stream()
                .filter(handler -> handler.match(booster))
                .flatMap(handler -> handler.getPlayers(booster).stream())
                .map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .toList();
    }

    @SuppressWarnings("unchecked")
    private void thx(Booster booster, UUID thankedId) {
        UUID buyerId = booster.getBuyer();

        SimulatorPlayer thanked = SimulatorPlayer.get(thankedId);
        if (thanked != null) {
            getPlayerName(buyerId).thenAccept(playerName -> {
                NotificationService.send(thanked, new Notification()
                        .setMessage(SimulatorI18n.of(SimulatorI18n.BOOSTER_THANKED_PLAYER, playerName))
                        .setStoreInHistory(true));
            });
        }

        SimulatorPlayer buyer = SimulatorPlayer.get(buyerId);
        if (buyer != null) {
            getPlayerName(thankedId).thenAccept(playerName -> {
                NotificationService.send(buyer, new Notification()
                        .setMessage(SimulatorI18n.of(SimulatorI18n.BOOSTER_THANKED_BY_PLAYER, playerName)));
            });
        }

        if (buyer != null || thanked != null) {
            ((BoosterThxHandler<SimulatorPlayer>) boosterThxHandler).thx(booster, buyer, thanked);
        }
    }

    private CompletableFuture<String> getPlayerName(UUID playerId) {
        return tabService.getTabView(playerId)
                .getFormattedComponent(playerId)
                .thenApply(component -> component.toLegacyText());
    }

}
