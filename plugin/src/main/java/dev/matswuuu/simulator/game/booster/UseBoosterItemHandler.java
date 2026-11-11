package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.game.UseItemHandler;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.requirement.RequirementService;

import java.util.UUID;

@SuppressWarnings({"rawtypes", "unchecked"})
public class UseBoosterItemHandler extends UseItemHandler<SimulatorPlayer, StatBoosterItem> {

    private final BoosterService boosterService;

    public UseBoosterItemHandler(SimulatorPlayerService playerService,
                                 BoosterService boosterService,
                                 MessageService messageService,
                                 RequirementService requirementService) {
        super(playerService, messageService, requirementService);
        this.boosterService = boosterService;
    }

    private Booster toBooster(StatBoosterItem item, UUID buyer) {
        return Booster.builder()
                .name(item.getName())
                .type(Booster.Type.valueOf(item.getBoosterType()))
                .buyer(buyer)
                .buff(item.getStat().getName())
                .value((float) item.getStat().getValue())
                .localizedName(item.getDisplayName())
                .emoji(item.getEmoji())
                .description(item.getDescription())
                .startTime(0)
                .endTime(item.getDuration().toMillis())
                .build();
    }

    @Override
    protected BigNumber onUseItem(SimulatorPlayer simulatorPlayer, StatBoosterItem item, BigNumber quantity) {
        int used = useBoosterItems(simulatorPlayer, item, (int) quantity.toDouble());
        return new BigNumber(used);
    }

    private int useBoosterItems(SimulatorPlayer simulatorPlayer, StatBoosterItem item, int count) {
        int used = Math.min(count, (int) item.getQuantity().toDouble());
        for (int i = 0; i < used; i++) {
            boosterService.startBooster(simulatorPlayer, toBooster(item, simulatorPlayer.getId()));
        }
        return used;
    }

}
