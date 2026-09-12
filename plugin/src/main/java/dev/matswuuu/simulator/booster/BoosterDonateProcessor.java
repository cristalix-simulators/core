package dev.matswuuu.simulator.booster;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.booster.config.BoosterItemDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

import java.util.Optional;

@SuppressWarnings({"rawtypes", "unchecked"})
public class BoosterDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService playerService;

    public BoosterDonateProcessor(GameObjectService gameObjectService,
                                  SimulatorPlayerService<?> playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    public boolean process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return gameObjectService.getDefinition(purchaseData.id())
                .filter(definition -> definition instanceof BoosterItemDefinition)
                .map(definition -> {
                    BoosterItem item = gameObjectService.create(definition);
                    item.setQuantity(new BigNumber(purchaseData.count()));
                    playerService.addItem(simulatorPlayer, item);
                    return true;
                })
                .orElse(false);
    }

}
