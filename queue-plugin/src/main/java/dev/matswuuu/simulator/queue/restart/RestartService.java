package dev.matswuuu.simulator.queue.restart;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.restart.RestartStatePayload;
import dev.matswuuu.simulator.restart.ScheduleRestartPayload;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.IRealmService;

@Slf4j
public class RestartService {

    private final ISocketClient socketClient;
    private final IRealmService realmService;

    @Getter
    private volatile Long restartTimeMillis;
    @Getter
    private volatile String reason;
    private volatile boolean executed;

    public RestartService(ISocketClient socketClient, IRealmService realmService) {
        this.socketClient = socketClient;
        this.realmService = realmService;
    }

    public void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(ScheduleRestartPayload.class.getName())
                        .namespace(SimulatorPlugin.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.addListener(ScheduleRestartPayload.class,
                (_, payload) -> schedule(payload.getDelayMillis(), payload.getReason()));
        log.info("Restart service initialized");
    }

    public boolean isScheduled() {
        return restartTimeMillis != null && !executed;
    }

    public long getUntilRestart() {
        Long time = restartTimeMillis;
        return time == null ? -1 : time - System.currentTimeMillis();
    }

    public void schedule(long delayMillis, String reason) {
        this.restartTimeMillis = System.currentTimeMillis() + Math.max(0, delayMillis);
        this.reason = reason == null || reason.isBlank() ? "*" : reason;
        this.executed = false;
        log.info("Restart scheduled at {}. Reason: {}", this.restartTimeMillis, this.reason);
        broadcast();
    }

    public void cancel() {
        if (restartTimeMillis == null) {
            return;
        }
        log.info("Scheduled restart cancelled");
        this.restartTimeMillis = null;
        this.reason = null;
        this.executed = false;
        broadcast();
    }

    public void tick() {
        if (restartTimeMillis != null && !executed && System.currentTimeMillis() >= restartTimeMillis) {
            executed = true;
            log.info("Scheduled restart time reached. Game servers are draining into the queue");
        }
    }

    private void broadcast() {
        Long time = restartTimeMillis;
        RestartStatePayload payload = new RestartStatePayload(
                time != null,
                time == null ? 0L : time,
                reason,
                realmService.getCurrentRealmInfo().getRealmId());
        socketClient.write(SimulatorPlugin.NAMESPACE, payload);
        log.info("Broadcast restart state: {}", payload);
    }

}
