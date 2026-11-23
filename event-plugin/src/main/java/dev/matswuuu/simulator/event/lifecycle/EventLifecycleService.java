package dev.matswuuu.simulator.event.lifecycle;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.SaveEventRewardPayload;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.PlayerUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.endscreen.data.EndScreen;
import gg.cristalix.wada.component.endscreen.data.EndStatus;
import gg.cristalix.wada.component.reactiveprogress.IReactiveProgressManager;
import gg.cristalix.wada.component.reactiveprogress.data.type.ScreenReactiveProgress;
import gg.cristalix.wada.math.Relative;
import gg.cristalix.wada.math.V3;
import org.bukkit.entity.Player;
import ru.cristalix.core.network.ISocketClient;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.transfer.ITransferService;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class EventLifecycleService {

    private final ISocketClient socketClient;
    private final ITransferService transferService;
    private final EventArena<?> arena;
    private final ConfigSupplier<EventLifecycleConfig> lifecycleConfig;
    private ScreenReactiveProgress timerBar;

    public EventLifecycleService(ISocketClient socketClient,
                                 ITransferService transferService,
                                 EventArena<?> arena,
                                 ConfigSupplier<EventLifecycleConfig> lifecycleConfig) {
        this.socketClient = socketClient;
        this.transferService = transferService;
        this.arena = arena;
        this.lifecycleConfig = lifecycleConfig;
    }

    private void startTimerBar(EventArena<?> arena, long gameStartTime, Duration gameDuration) {
        ScreenReactiveProgress timerBar = ScreenReactiveProgress.builder()
                .relative(Relative.TOP)
                .position(new V3(0, 16))
                .adjustForTimer(true)
                .hideOnTab(true)
                .textShadow(true)
                .timestamp(gameDuration.toSeconds())
                .build();
        this.timerBar = timerBar;
        IReactiveProgressManager progressManager = Wada.get().getReactiveProgressManager();
        progressManager.show(timerBar, arena.getPlayers());
        arena.getContext().every(20, task -> {
            long secondsLeft = (gameDuration.toMillis() - (System.currentTimeMillis() - gameStartTime)) / 1000;
            if (secondsLeft <= 0) {
                task.cancel();
                progressManager.remove(timerBar, arena.getPlayers());
                this.timerBar = null;
                return;
            }

            long minutes = secondsLeft / 60;
            long seconds = secondsLeft % 60;
            progressManager.setText(timerBar, SimulatorI18n.of(
                    SimulatorI18n.EVENT_ENDING_TIMER,
                    String.format("%02d", minutes),
                    String.format("%02d", seconds)
            ));
        });
    }

    private void transferPlayersBack() {
        Multimap<RealmId, UUID> playersByRealm = HashMultimap.create();
        for (EventPlayer eventPlayer : arena.getEventPlayers()) {
            EventPlayerMetadata metadata = eventPlayer.getMetadata();
            playersByRealm.put(metadata.getBackRealmId(), eventPlayer.getId());
        }
        playersByRealm.asMap().forEach((realmId, playerIds) -> transferService.transferBatch(playerIds, realmId));
    }

    public void prepare() {
        EventLifecycleConfig config = lifecycleConfig.get();
        Duration preparingDuration = config.getPreparingDuration();

        Duration countingDelay = preparingDuration.minus(config.getPreparingCounting().getDuration());
        arena.getContext().after(countingDelay.toMillis() / 50, _ ->
            Wada.get().getCountingManager().show(
                    config.getPreparingCounting().toCounting(), arena.getPlayers())
        );
        arena.getContext().after(preparingDuration.toMillis() / 50, _ -> start());
    }

    public void start() {
        arena.setGameState(GameState.STARTED);

        EventLifecycleConfig config = lifecycleConfig.get();
        Duration gameDuration = config.getGameDuration();
        long gameStartTime = System.currentTimeMillis();

        for (Player player : arena.getPlayers()) {
            PlayerUtils.changeLockState(player, false);
        }

        startTimerBar(arena, gameStartTime, gameDuration);

        arena.getContext().after(gameDuration.toMillis() / 50, _ -> end());
    }

    /**
     * Brings a player who joined after the game had started up to date: the start sequence
     * already ran for everyone else, so the player is unlocked and shown the running timer here.
     */
    public void handleLateJoin(Player player) {
        if (arena.getGameState() != GameState.STARTED) return;

        PlayerUtils.changeLockState(player, false);
        ScreenReactiveProgress timerBar = this.timerBar;
        if (timerBar != null) {
            Wada.get().getReactiveProgressManager().show(timerBar, player);
        }
    }

    public void end() {
        if (arena.getGameState() == GameState.ENDED) return;
        arena.setGameState(GameState.ENDED);

        EventLifecycleConfig config = lifecycleConfig.get();
        List<EventPlayer> eventPlayers = arena.getEventPlayers().stream()
                .sorted(Comparator.comparingInt(EventPlayer::getGamePoints).reversed())
                .toList();
        for (int i = 0; i < eventPlayers.size(); i++) {
            EventPlayer eventPlayer = eventPlayers.get(i);
            var statistics = eventPlayer.getStatistics().entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> e.getKey().displayName(),
                            e -> e.getKey().formatter().apply(e.getValue())
                    ));

            EndScreen endScreen = EndScreen.builder()
                    .endStatus(i <= 2 ? EndStatus.WIN : EndStatus.LOSE)
                    .stats(statistics)
                    .buttonsEnabled(false)
                    .build();
            Wada.get().getEndScreenManager().show(endScreen, eventPlayer.getPlayer());
        }

        Map<UUID, Integer> places = new HashMap<>();
        AtomicInteger place = new AtomicInteger();
        eventPlayers.stream()
                .sorted(Comparator.comparingInt(EventPlayer::getGamePoints).reversed())
                .forEachOrdered(player -> places.put(player.getId(), place.incrementAndGet()));

        String eventId = arena.getData().getInfo().getType();
        socketClient.write(SimulatorPlugin.NAMESPACE, new SaveEventRewardPayload(eventId, places));
        arena.getContext().after(config.getEndDuration().toMillis() / 50, _ -> transferPlayersBack());
    }

}
