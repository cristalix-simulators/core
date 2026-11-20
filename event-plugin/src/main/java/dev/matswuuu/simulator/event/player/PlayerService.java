package dev.matswuuu.simulator.event.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.player.config.PlayerConfig;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.Humanizer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.hud.data.AlivePlayers;
import gg.cristalix.wada.component.hud.data.alive.AlivePlayerEntry;
import gg.cristalix.wada.component.hud.data.score.ScoreTop;
import gg.cristalix.wada.component.hud.data.score.ScoreTopRow;
import gg.cristalix.wada.component.reactiveprogress.IReactiveProgressManager;
import gg.cristalix.wada.component.reactiveprogress.data.type.ScreenReactiveProgress;
import gg.cristalix.wada.math.V3;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class PlayerService {

    private final EventWorldService worldService;
    private final EventArena<?> arena;
    private final ConfigSupplier<PlayerConfig> playerConfig;

    public PlayerService(EventWorldService worldService,
                         EventArena<?> arena,
                         ConfigSupplier<PlayerConfig> playerConfig) {
        this.worldService = worldService;
        this.arena = arena;
        this.playerConfig = playerConfig;

        arena.getContext().subscribe(PlayerDeathEvent.class, event -> {
            Player player = event.getEntity();
            EventPlayer eventPlayer = player.getBungeePlayer();
            scheduleReborn(eventPlayer);
            event.setCancelled(true);
        });
    }

    public void updateAlivePlayers() {
        if (arena.getGameState() != GameState.STARTED) return;

        List<AlivePlayerEntry> entries = arena.getEventPlayers().stream()
                .map(eventPlayer -> AlivePlayerEntry.of(eventPlayer.getPlayer(), !eventPlayer.isAlive()))
                .toList();
        AlivePlayers alivePlayers = AlivePlayers.builder()
                .position(new V3(0, 16 + 30 + 14)) // 30 - timer bar Y
                .players(entries)
                .build();
        Wada.get().getHudManager().show(alivePlayers, arena.getPlayers());
    }

    public void updateTop() {
        if (arena.getGameState() != GameState.STARTED) return;

        List<ScoreTopRow> rows = arena.getEventPlayers().stream()
                .sorted(Comparator.comparingInt(EventPlayer::getGamePoints).reversed())
                .map(eventPlayer -> ScoreTopRow.of(
                        eventPlayer.getPlayer(),
                        eventPlayer.getGamePoints(),
                        SimulatorI18n.of(Humanizer.plural(
                                eventPlayer.getGamePoints(),
                                SimulatorI18n.EVENT_GAME_POINT_ONE,
                                SimulatorI18n.EVENT_GAME_POINT_FEW,
                                SimulatorI18n.EVENT_GAME_POINT_MANY
                        ))
                ))
                .toList();

        ScoreTop scoreTop = ScoreTop.builder()
                .rows(rows.isEmpty() ? Collections.emptyList() : rows.subList(0, Math.min(2, rows.size())))
                .build();
        Wada.get().getHudManager().show(scoreTop, arena.getPlayers());
    }

    public void scheduleReborn(EventPlayer eventPlayer) {
        Player player = eventPlayer.getPlayer();
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(arena.getSpawnLocation());

        long delaySeconds = playerConfig.get().getRebornDelay().getSeconds();
        ScreenReactiveProgress timerBar = ScreenReactiveProgress.builder()
                .adjustForTimer(true)
                .small(true)
                .timestamp(delaySeconds)
                .build();
        IReactiveProgressManager progressManager = Wada.get().getReactiveProgressManager();
        progressManager.show(timerBar, player);

        long rebornStartTime = System.currentTimeMillis();
        arena.getContext().every(20, task -> {
            long secondsLeft = delaySeconds - (System.currentTimeMillis() - rebornStartTime) / 1000;
            if (secondsLeft <= 0) {
                player.teleport(worldService.getNextSpawnLocation());
                player.setGameMode(GameMode.ADVENTURE);
                player.setInvulnerableTicks(20 * 3);

                task.cancel();
                progressManager.remove(timerBar, player);
                return;
            }

            long minutes = secondsLeft / 60;
            long seconds = secondsLeft % 60;
            progressManager.setText(timerBar, SimulatorI18n.of(
                    SimulatorI18n.EVENT_REBORN_TIMER,
                    String.format("%02d", minutes),
                    String.format("%02d", seconds)
            ));
        });
    }

}
