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
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class GlobalStatBoosterHandler extends StatBoosterHandler {

    public GlobalStatBoosterHandler(StatService statService,
                                    Supplier<Collection<Booster>> activeBoosters) {
        super(statService, activeBoosters);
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
                .setMessage("§a%s §7x%s §7запущен игроком §a%s".formatted(
                        booster.getLocalizedName(), (int) booster.getValue(), playerName(booster.getBuyer())))
                .setStoreInHistory(true));
    }

    @Override
    public void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        super.removeBooster(simulatorPlayer, booster);
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§c%s§7 закончился".formatted(booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

    @Override
    public void extendBooster(SimulatorPlayer simulatorPlayer, Booster booster, long milliseconds) {
        NotificationService.send(simulatorPlayer, new Notification()
                .setMessage("§a%s§7 был продлен".formatted(booster.getLocalizedName()))
                .setStoreInHistory(true));
    }

    private String playerName(UUID playerId) {
        String name = Bukkit.getOfflinePlayer(playerId).getName();
        return name == null ? playerId.toString() : name;
    }

}
