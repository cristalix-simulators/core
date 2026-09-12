package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.game.UseItemHandler;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

import java.util.UUID;

@SuppressWarnings({"rawtypes", "unchecked"})
public class UseBoosterItemHandler extends UseItemHandler<SimulatorPlayer, BoosterItem> {

    private final BoosterService boosterService;

    public UseBoosterItemHandler(SimulatorPlayerService playerService,
                                 BoosterService boosterService) {
        super(playerService);
        this.boosterService = boosterService;
    }

    private Booster toBooster(BoosterItem item, UUID buyer) {
        return Booster.builder()
                .name(item.getName())
                .type(Booster.Type.valueOf(item.getBoosterType()))
                .buyer(buyer)
                .buff(item.getBuff())
                .value(item.getValue())
                .localizedName(item.getLocalizedName())
                .emoji(item.getEmoji())
                .description(item.getDescription())
                .startTime(0)
                .endTime(item.getDurationMillis())
                .build();
    }

    @Override
    protected BigNumber onUseItem(SimulatorPlayer simulatorPlayer, BoosterItem item, BigNumber quantity) {
        int used = useBoosterItems(simulatorPlayer, item, (int) quantity.toDouble());
        return new BigNumber(used);
    }

    private int useBoosterItems(SimulatorPlayer simulatorPlayer, BoosterItem item, int count) {
        int used = Math.min(count, (int) item.getQuantity().toDouble());
        for (int i = 0; i < used; i++) {
            boosterService.startBooster(simulatorPlayer, toBooster(item, simulatorPlayer.getId()));
        }
        return used;
    }

}
