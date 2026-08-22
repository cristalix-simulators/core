package dev.matswuuu.simulator.event.lifecycle;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.util.PlayerUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.endscreen.data.EndScreen;
import gg.cristalix.wada.component.reactiveprogress.IReactiveProgressManager;
import gg.cristalix.wada.component.reactiveprogress.data.type.ScreenReactiveProgress;
import gg.cristalix.wada.math.Relative;
import gg.cristalix.wada.math.V3;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.stream.Collectors;

public class EventLifecycleService {

    private final ConfigSupplier<EventLifecycleConfig> lifecycleConfig;

    public EventLifecycleService(ConfigSupplier<EventLifecycleConfig> lifecycleConfig) {
        this.lifecycleConfig = lifecycleConfig;
    }

    private void startTimerBar(EventArena<?> arena) {
        EventLifecycleConfig config = lifecycleConfig.get();
        Duration gameDuration = config.getGameDuration();
        ScreenReactiveProgress timerBar = ScreenReactiveProgress.builder()
                .relative(Relative.TOP)
                .position(new V3(0, 16))
                .adjustForTimer(true)
                .hideOnTab(true)
                .timestamp(gameDuration.toSeconds())
                .build();
        IReactiveProgressManager progressManager = Wada.get().getReactiveProgressManager();
        progressManager.show(timerBar, arena.getPlayers());
        arena.getContext().every(20, task -> {
            long gameStartTime = arena.getStartTime() + config.getPreparingDuration().toMillis();
            long secondsLeft = (gameDuration.toMillis() - (System.currentTimeMillis() - gameStartTime)) / 1000;
            if (secondsLeft <= 0) {
                task.cancel();
                progressManager.remove(timerBar, arena.getPlayers());
                return;
            }
            long minutes = secondsLeft / 60;
            long seconds = secondsLeft % 60;
            progressManager.setText(timerBar, "Игра закончится через %02d:%02d".formatted(minutes, seconds));
        });
    }

    public void prepare(EventArena<?> arena) {
        EventLifecycleConfig config = lifecycleConfig.get();
        Wada.get().getCountingManager().show(
                config.getPreparingCounting().toCounting(), arena.getPlayers());
        arena.getContext().after(config.getPreparingDuration().toMillis() / 50, _ -> start(arena));
    }

    public void start(EventArena<?> arena) {
        EventLifecycleConfig config = lifecycleConfig.get();
        for (Player player : arena.getPlayers()) {
            PlayerUtils.changeLockState(player, false);
        }

        startTimerBar(arena);

        arena.getContext().after(config.getGameDuration().toMillis() / 50, _ -> end(arena));
    }

    public void end(EventArena<?> arena) {
        for (EventPlayer eventPlayer : arena.getEventPlayers()) {
            var statistics = eventPlayer.getStatistics().entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> e.getKey().displayName(),
                            e -> e.getKey().formatter().apply(e.getValue())
                    ));

            EndScreen endScreen = EndScreen.builder()
                    .stats(statistics)
                    .buttonsEnabled(false)
                    .build();
            Wada.get().getEndScreenManager().show(endScreen, eventPlayer.getPlayer());
        }

    }

}
