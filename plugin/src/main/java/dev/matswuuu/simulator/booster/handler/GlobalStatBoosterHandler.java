package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;
import java.util.stream.Collectors;

public class GlobalStatBoosterHandler extends StatBoosterHandler {

    public GlobalStatBoosterHandler(StatService statService) {
        super(statService);
    }

    @Override
    public Booster.Type getBoosterType() {
        return Booster.Type.GLOBAL;
    }

    @Override
    public Collection<UUID> getPlayers(Booster booster) {
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getUniqueId)
                .collect(Collectors.toSet());
    }

    @Override
    public void applyBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        super.applyBooster(simulatorPlayer, booster);
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§aGlobal booster §f%s §ax%s §aactivated by §f%s§a!".formatted(
                        booster.getLocalizedName(), (int) booster.getValue(), playerName(booster.getBuyer())))
                .setStoreInHistory(true));
    }

    @Override
    public void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        super.removeBooster(simulatorPlayer, booster);
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§cGlobal booster §f%s §cended.".formatted(booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

    @Override
    public void extendBooster(SimulatorPlayer simulatorPlayer, Booster booster, long milliseconds) {
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§aGlobal booster §f%s §aextended.".formatted(booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

    private String playerName(UUID playerId) {
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString() : name;
    }

}
