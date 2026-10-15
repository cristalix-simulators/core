package dev.matswuuu.simulator.booster;

import dev.matswuuu.simulator.base.BaseServiceApp;


import dev.matswuuu.simulator.booster.event.BoosterEndPayload;
import dev.matswuuu.simulator.booster.event.BoosterExtendPayload;
import dev.matswuuu.simulator.booster.event.BoosterStartPayload;
import dev.matswuuu.simulator.booster.event.BoosterStopPayload;
import dev.matswuuu.simulator.booster.event.PlayerBuyBoosterPayload;
import dev.matswuuu.simulator.booster.event.PlayerRewardForBoosterThxPayload;
import dev.matswuuu.simulator.booster.event.PlayerThxBoosterPayload;
import dev.matswuuu.simulator.bot.SendBotNotificationPayload;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.permissions.IPermissionService;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.time.Duration;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Authoritative global/local booster queue
 *
 * <p>Queue id is the booster name for {@link Booster.Type#GLOBAL} boosters,
 * or {@code name + "-" + buyer} for {@link Booster.Type#LOCAL} ones.
 * Only one booster runs per queue id; further purchases from other buyers
 * wait in a FIFO queue, while a purchase from the same buyer extends the
 * running booster instead of queueing.
 */
@Slf4j
public class BoosterService {

    private final Map<String, Queue<Booster>> scheduledBoosters = new ConcurrentHashMap<>();
    private final Map<String, Booster> runningBoosters = new ConcurrentHashMap<>();
    private final IPermissionService permissionService;
    private final ISocketClient socketClient;
    private final ScheduledExecutorService scheduler;

    private ScheduledFuture<?> tick;

    public BoosterService(IPermissionService permissionService,
                          ISocketClient socketClient,
                          ScheduledExecutorService scheduler) {
        this.permissionService = permissionService;
        this.socketClient = socketClient;
        this.scheduler = scheduler;
    }

    public static String humanReadableFormat(Duration duration) {
        long totalSeconds = duration.getSeconds();
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder result = new StringBuilder();
        if (days > 0) result.append(days).append("д ");
        if (hours > 0) result.append(hours).append("ч ");
        if (minutes > 0) result.append(minutes).append("мин ");
        if (seconds > 0 || result.isEmpty()) result.append(seconds).append("с");
        return result.toString().trim();
    }

    private boolean isRunning(String queueId) {
        return runningBoosters.containsKey(queueId);
    }

    private boolean canExtend(Booster booster) {
        String queueId = booster.getQueueId();
        Booster runningBooster = runningBoosters.get(queueId);
        if (runningBooster == null) return false;

        return runningBooster.getBuyer().equals(booster.getBuyer())
                && !scheduledBoosters.containsKey(queueId);
    }

    public void init() {
        this.tick = scheduler.scheduleAtFixedRate(() -> {
            try {
                run();
            } catch (Exception e) {
                log.error("Failed to update booster states", e);
            }
        }, 0, 2, TimeUnit.SECONDS);

        socketClient.registerCapabilities(
                Capability.builder()
                        .className(PlayerBuyBoosterPayload.class.getName())
                        .notification(false)
                        .namespace(BaseServiceApp.NAMESPACE)
                        .build(),
                Capability.builder()
                        .className(PlayerThxBoosterPayload.class.getName())
                        .notification(false)
                        .namespace(BaseServiceApp.NAMESPACE)
                        .build(),
                Capability.builder()
                        .className(BoosterStopPayload.class.getName())
                        .notification(false)
                        .namespace(BaseServiceApp.NAMESPACE)
                        .build()
        );

        socketClient.addListener(PlayerBuyBoosterPayload.class, (_, payload) -> {
            payload.setResponse(scheduleBooster(payload.getBooster()));
            socketClient.write(BaseServiceApp.NAMESPACE, payload);
        });

        socketClient.addListener(PlayerThxBoosterPayload.class, (_, payload) -> {
            payload.setResponse(playerThx(payload.getPlayerId()));
            socketClient.write(BaseServiceApp.NAMESPACE, payload);
        });

        socketClient.addListener(BoosterStopPayload.class, (_, payload) -> {
            payload.setResponse(stopBooster(payload.getQueueId()));
            socketClient.write(BaseServiceApp.NAMESPACE, payload);
        });
    }

    public void destroy() {
        if (tick != null) {
            tick.cancel(false);
        }
    }

    public void run() {
        runningBoosters.entrySet().stream()
                .filter(e -> e.getValue().isFinished())
                .map(Map.Entry::getKey)
                .toList()
                .forEach(this::stopBooster);

        for (Map.Entry<String, Queue<Booster>> e : scheduledBoosters.entrySet()) {
            if (runningBoosters.containsKey(e.getKey())) continue;

            Queue<Booster> queue = e.getValue();
            Booster booster = queue.poll();
            if (booster == null) continue;
            startBooster(booster);

            if (queue.isEmpty()) scheduledBoosters.remove(e.getKey());
        }
    }

    public String scheduleBooster(Booster booster) {
        String queueId = booster.getQueueId();
        if (canExtend(booster)) {
            return extendBooster(queueId, booster.getDuration());
        }

        Queue<Booster> queue = scheduledBoosters.get(queueId);

        if (!isRunning(queueId) && queue == null) {
            return startBooster(booster);
        } else {
            if (queue == null) {
                queue = scheduledBoosters.computeIfAbsent(queueId, _ -> new LinkedList<>());
            }

            queue.add(booster);
            log.info("Scheduled booster {}", booster);
            return "scheduled";
        }
    }

    private String startBooster(Booster booster) {
        booster.start();
        String queueId = booster.getQueueId();
        runningBoosters.put(queueId, booster);
        socketClient.write(BaseServiceApp.NAMESPACE, new BoosterStartPayload(booster));

        log.info("Start booster {}", booster);

        if (booster.getType() == Booster.Type.GLOBAL) {
            permissionService.getPermissionContext(booster.getBuyer()).thenAccept(context -> {
                String playerName = context.toDisplayName();
                Duration duration = Duration.ofMillis(booster.getDuration());
                var payload = new SendBotNotificationPayload(
                        "booster-start",
                        Map.of(
                                "%booster_name%", booster.getLocalizedName(),
                                "%booster_value%", String.valueOf(booster.getValue()),
                                "%booster_duration%", humanReadableFormat(duration),
                                "%player_name%", playerName
                        )
                );
                socketClient.write(BaseServiceApp.NAMESPACE, payload);
            });
        }

        return "started";
    }

    public String stopBooster(String queueId) {
        Booster booster = runningBoosters.remove(queueId);
        if (booster == null) return "not-found";
        socketClient.write(BaseServiceApp.NAMESPACE, new BoosterEndPayload(booster));

        log.info("Booster {} was stopped", booster);
        return "stopped";
    }

    public String extendBooster(String queueId, long extendTime) {
        Booster booster = runningBoosters.get(queueId);
        if (booster == null) return "not-found";
        booster.extend(extendTime);
        socketClient.write(BaseServiceApp.NAMESPACE, new BoosterExtendPayload(booster));

        log.info("Booster {} was extended. Extend time: {}ms", booster, extendTime);
        return "extended";
    }

    public String playerThx(UUID playerId) {
        var boosters = runningBoosters.values().stream()
                .filter(booster -> booster.getType() == Booster.Type.GLOBAL)
                .filter(booster -> !booster.isFinished())
                .filter(booster -> booster.getThxPlayers().add(playerId))
                .collect(Collectors.toSet());

        log.info("{} thanked for boosters {}", playerId, boosters);
        socketClient.write(BaseServiceApp.NAMESPACE, new PlayerRewardForBoosterThxPayload(playerId, boosters));
        return boosters.isEmpty() ? "no-thx" : "thx";
    }

}
