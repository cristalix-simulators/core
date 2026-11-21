package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.booster.config.BoosterItemDefinition;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.alert.data.ItemTitle;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.cristalix.core.tab.ITabService;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class GlobalStatBoosterHandler extends StatBoosterHandler {

    private final ITabService tabService;
    private final GameObjectService gameObjectService;

    public GlobalStatBoosterHandler(StatService statService,
                                    Supplier<Collection<Booster>> activeBoosters,
                                    ITabService tabService,
                                    GameObjectService gameObjectService) {
        super(statService, activeBoosters);
        this.tabService = tabService;
        this.gameObjectService = gameObjectService;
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
    public boolean isRelevant(UUID playerId, Booster booster) {
        return true;
    }

    @Override
    public CompletableFuture<gg.cristalix.wada.component.booster.data.Booster> buildBooster(Booster booster) {
        UUID buyer = booster.getBuyer();
        return getPlayerName(buyer).thenApply(playerName ->
                gg.cristalix.wada.component.booster.data.Booster.builder()
                        .emoji(booster.getEmoji())
                        .title(NumberUtils.formatPercent(booster.getValue()) + "%")
                        .description(booster.getDescription())
                        .startTimestamp(booster.getStartTime())
                        .endTimestamp(booster.getEndTime())
                        .color(Palette.getByName(booster.getType().getColor()))
                        .ownerName(playerName)
                        .thankingEnabled(true)
                        .build());
    }

    @Override
    public void announceBooster(Collection<Player> players, Booster booster) {
        getPlayerName(booster.getBuyer()).thenAccept(playerName -> {
            for (Player player : players) {
                SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
                if (simulatorPlayer == null) continue;
                NotificationService.send(simulatorPlayer, new Notification()
                        .setMessage(SimulatorI18n.of(
                                SimulatorI18n.BOOSTER_GLOBAL_STARTED,
                                booster.getLocalizedName(), booster.getValue(), playerName))
                        .setStoreInHistory(true));
            }
            sendBoosterTitle(players, booster, playerName);
        });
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

    private CompletableFuture<String> getPlayerName(UUID playerId) {
        return tabService.getTabView(playerId)
                .getFormattedComponent(playerId)
                .thenApply(component -> component.toLegacyText());
    }

    private void sendBoosterTitle(Collection<Player> players, Booster booster, String playerName) {
        String title = SimulatorI18n.of(SimulatorI18n.BOOSTER_THANK_TITLE, booster.getLocalizedName());
        String subtitle = SimulatorI18n.of(SimulatorI18n.BOOSTER_THANK_SUBTITLE, playerName);
        ItemStack itemStack = gameObjectService.<BoosterItem, BoosterItemDefinition>getDefinition(booster.getName())
                .map(definition -> definition.getItemDisplay().<ItemStack>getItem())
                .orElse(null);

        ItemTitle itemTitle = ItemTitle.builder()
                .title(title)
                .subTitle(subtitle)
                .itemStack(itemStack)
                .build();
        Wada.get().getAlertManager().sendItemTitle(itemTitle, players);
    }

}
