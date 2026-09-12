package dev.matswuuu.simulator.booster;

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
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class BoosterService {

    private final Set<BoosterHandler> boosterHandlers = new HashSet<>();
    private final Map<String, Booster> runningBoosters = new HashMap<>();
    private final ISocketClient socketClient;
    private final String namespace;

    public BoosterService(ISocketClient socketClient,
                          String namespace) {
        this.socketClient = socketClient;
        this.namespace = namespace;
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
                        .notification(true)
                        .namespace(namespace)
                        .build(),
                Capability.builder()
                        .className(BoosterEndPayload.class.getName())
                        .notification(true)
                        .namespace(namespace)
                        .build(),
                Capability.builder()
                        .className(BoosterExtendPayload.class.getName())
                        .notification(true)
                        .namespace(namespace)
                        .build(),
                Capability.builder()
                        .className(PlayerRewardForBoosterThxPayload.class.getName())
                        .notification(true)
                        .namespace(namespace)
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
    }

    public void startBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        socketClient.<PlayerBuyBoosterPayload>writeAndAwaitResponse(namespace, new PlayerBuyBoosterPayload(booster))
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
        return socketClient.<BoosterStopPayload>writeAndAwaitResponse(namespace, new BoosterStopPayload(queueId))
                .thenApply(BoosterStopPayload::getResponse);
    }

    public void playerThx(SimulatorPlayer simulatorPlayer) {
        socketClient.write(namespace, new PlayerThxBoosterPayload(simulatorPlayer.getId()));
    }

    public void applyActiveBoosters(Player player) {
        for (Booster booster : runningBoosters.values()) {
            applyBooster(booster, Set.of(player));
        }
    }

    public void applyBooster(Booster booster, Collection<Player> players) {
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            for (Player player : players) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                if (simulatorPlayer == null) continue;
                if (!handler.getPlayers(booster).contains(simulatorPlayer.getId())) continue;
                handler.applyBooster(simulatorPlayer, booster);
            }
        }
    }

    public void startBooster(Booster booster) {
        runningBoosters.put(booster.getQueueId(), booster);
        applyBooster(booster, resolvePlayers(booster));
    }

    public void removeBooster(Booster booster) {
        runningBoosters.remove(booster.getQueueId());
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            for (Player player : resolvePlayers(booster)) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                if (simulatorPlayer == null) continue;
                handler.removeBooster(simulatorPlayer, booster);
            }
        }
    }

    public void extendBooster(Booster booster) {
        Booster oldBooster = updateBooster(booster);
        if (oldBooster == null) return;

        long milliseconds = booster.getEndTime() - oldBooster.getEndTime();
        for (BoosterHandler handler : boosterHandlers) {
            if (!handler.match(booster)) continue;

            for (Player player : resolvePlayers(booster)) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                if (simulatorPlayer == null) continue;
                handler.extendBooster(simulatorPlayer, booster, milliseconds);
            }
        }
    }

    public Booster updateBooster(Booster booster) {
        return runningBoosters.put(booster.getQueueId(), booster);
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
            NotificationService.send(thanked, new Notification()
                    .setMessage("§7Вы поблагодарили игрока §a%s§7 за бустеры!".formatted(playerName(buyerId)))
                    .setStoreInHistory(true));
        }

        SimulatorPlayer buyer = SimulatorPlayer.get(buyerId);
        if (buyer != null) {
            NotificationService.send(buyer, new Notification()
                    .setMessage("§7Вас поблагодарил игрок §a%s§7 за бустеры!".formatted(playerName(thankedId))));
        }
    }

    private String playerName(UUID playerId) {
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString() : name;
    }

}
