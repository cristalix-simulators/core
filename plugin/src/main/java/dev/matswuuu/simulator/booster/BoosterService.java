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
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.booster.data.BoosterSettings;
import gg.cristalix.wada.transfer.ModTransfer;
import lombok.extern.slf4j.Slf4j;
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
    private final ISocketClient socketClient;
    private final ITabService tabService;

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
                startBooster(payload.getBooster()));

        socketClient.addListener(BoosterEndPayload.class, (_, payload) ->
                removeBooster(payload.getBooster()));

        socketClient.addListener(BoosterExtendPayload.class, (_, payload) ->
                extendBooster(payload.getBooster()));

        socketClient.addListener(PlayerRewardForBoosterThxPayload.class, (_, payload) -> {
            UUID thankedId = payload.getTarget();
            for (Booster booster : payload.getBoosters()) {
                updateBooster(booster);
                thx(thankedId, booster.getBuyer());
            }
        });

        BoosterSettings settings = BoosterSettings.builder()
                .maxVisible(5)
                .build();
        Wada.get().getBoosterManager().setSettings(settings);
    }

    private void broadcastBoosterEnable(Collection<Player> players, gg.cristalix.wada.component.booster.data.Booster booster) {
        for (Player player : players) {
            new ModTransfer()
                    .writeByte(3)
                    .modify(booster::serialize)
                    .writeBoolean(booster.isThanking(player))
                    .send("w4:b12r:enable", player);
        }
    }

    private void broadcastBoosterDisable(Collection<Player> players, gg.cristalix.wada.component.booster.data.Booster booster) {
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
                                .setMessage("§a%s§7 добавлен в очередь".formatted(booster.getLocalizedName()))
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

    public void applyActiveBoosters(Player player) {
        for (Booster booster : runningBoosters.values()) {
            applyBooster(booster, Set.of(player));
        }
    }

    public void applyBooster(Booster booster, Collection<Player> players) {
        String queueId = booster.getQueueId();
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            Collection<UUID> handlerPlayerIds = handler.getPlayers(booster);
            List<Player> relevantPlayers = players.stream()
                    .filter(player -> {
                        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                        return simulatorPlayer != null && handlerPlayerIds.contains(simulatorPlayer.getId());
                    })
                    .toList();
            if (relevantPlayers.isEmpty()) continue;

            for (Player player : relevantPlayers) {
                handler.applyBooster(player.getBungeePlayer(), booster);
            }

            if (wadaBoosters.containsKey(queueId)) {
                broadcastBoosterEnable(relevantPlayers, wadaBoosters.get(queueId));
            } else {
                handler.buildBooster(booster).thenAccept(wadaBooster -> {
                    wadaBoosters.put(queueId, wadaBooster);
                    broadcastBoosterEnable(relevantPlayers, wadaBooster);
                });
            }
        }
    }

    public void startBooster(Booster booster) {
        runningBoosters.put(booster.getQueueId(), booster);
        applyBooster(booster, resolvePlayers(booster));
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
        Booster oldBooster = updateBooster(booster);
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
            if (wadaBooster != null) {
                new ModTransfer()
                        .writeByte(1)
                        .writeUUID(wadaBooster.getUuid())
                        .writeLong(booster.getEndTime())
                        .send("w4:b12r:time:end", players);
            }
        }
    }

    public Booster updateBooster(Booster booster) {
        new ModTransfer()
                .writeByte(1)
                .send("w4:b12r:thx:visual", resolveOnlinePlayers(booster.getThxPlayers()));
        return runningBoosters.put(booster.getQueueId(), booster);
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

    private void thx(UUID thankedId, UUID buyerId) {
        SimulatorPlayer thanked = SimulatorPlayer.get(thankedId);
        if (thanked != null) {
            getPlayerName(thankedId).thenAccept(playerName -> {
                NotificationService.send(thanked, new Notification()
                        .setMessage("§7Вы поблагодарили игрока §a%s§7 за бустеры!".formatted(playerName))
                        .setStoreInHistory(true));
            });
        }

        SimulatorPlayer buyer = SimulatorPlayer.get(buyerId);
        if (buyer != null) {
            getPlayerName(thankedId).thenAccept(playerName -> {
                NotificationService.send(buyer, new Notification()
                        .setMessage("§7Вас поблагодарил игрок §a%s§7 за бустеры!".formatted(playerName)));
            });
        }
    }

    private CompletableFuture<String> getPlayerName(UUID playerId) {
        return tabService.getTabView(playerId)
                .getFormattedComponent(playerId)
                .thenApply(component -> component.toLegacyText());
    }

}
