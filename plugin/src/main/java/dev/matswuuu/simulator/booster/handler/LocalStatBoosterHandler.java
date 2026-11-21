package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.common.constant.WadaTranslate;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class LocalStatBoosterHandler extends StatBoosterHandler {

    public LocalStatBoosterHandler(StatService statService,
                                   Supplier<Collection<Booster>> activeBoosters) {
        super(statService, activeBoosters);
    }

    @Override
    public Booster.Type getBoosterType() {
        return Booster.Type.LOCAL;
    }

    @Override
    public Collection<UUID> getPlayers(Booster booster) {
        return List.of(booster.getBuyer());
    }

    @Override
    public boolean isRelevant(UUID playerId, Booster booster) {
        return booster.getBuyer().equals(playerId);
    }

    @Override
    public CompletableFuture<gg.cristalix.wada.component.booster.data.Booster> buildBooster(Booster booster) {
        gg.cristalix.wada.component.booster.data.Booster wadaBooster =
                gg.cristalix.wada.component.booster.data.Booster.builder()
                        .emoji(booster.getEmoji())
                        .title(NumberUtils.formatPercent(booster.getValue()) + "%")
                        .description(booster.getDescription())
                        .startTimestamp(booster.getStartTime())
                        .endTimestamp(booster.getEndTime())
                        .color(Palette.getByName(booster.getType().getColor()))
                        .ownerName(WadaTranslate.BOOSTER_LOCAL)
                        .build();
        return CompletableFuture.completedFuture(wadaBooster);
    }

    @Override
    public void announceBooster(Collection<Player> players, Booster booster) {
        for (Player player : players) {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (simulatorPlayer == null) continue;
            NotificationService.send(simulatorPlayer, new Notification()
                    .setMessage(SimulatorI18n.of(
                            SimulatorI18n.BOOSTER_LOCAL_STARTED,
                            booster.getLocalizedName(), (int) booster.getValue()))
                    .setStoreInHistory(true));
        }
    }

    @Override
    public void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        super.removeBooster(simulatorPlayer, booster);
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage(SimulatorI18n.of(SimulatorI18n.BOOSTER_ENDED, booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

    @Override
    public void extendBooster(SimulatorPlayer simulatorPlayer, Booster booster, long milliseconds) {
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage(SimulatorI18n.of(SimulatorI18n.BOOSTER_EXTENDED, booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

}
