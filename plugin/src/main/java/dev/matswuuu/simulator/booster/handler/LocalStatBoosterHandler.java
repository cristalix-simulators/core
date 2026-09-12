package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class LocalStatBoosterHandler extends StatBoosterHandler {

    public LocalStatBoosterHandler(StatService statService) {
        super(statService);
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
    public void applyBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        super.applyBooster(simulatorPlayer, booster);
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§aPersonal booster §f%s §ax%s §aactivated!".formatted(
                        booster.getLocalizedName(), (int) booster.getValue()))
                .setStoreInHistory(true));
    }

    @Override
    public void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        super.removeBooster(simulatorPlayer, booster);
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§cPersonal booster §f%s §cended.".formatted(booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

    @Override
    public void extendBooster(SimulatorPlayer simulatorPlayer, Booster booster, long milliseconds) {
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§aPersonal booster §f%s §aextended.".formatted(booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

}
