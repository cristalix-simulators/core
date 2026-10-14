package dev.matswuuu.simulator.booster;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.ItemDonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.booster.config.BoosterItemDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

@SuppressWarnings({"rawtypes", "unchecked"})
public class BoosterDonateProcessor extends ItemDonateProcessor<SimulatorPlayer, Void> {

    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService playerService;

    public BoosterDonateProcessor(GameObjectService gameObjectService,
                                  SimulatorPlayerService<?> playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    protected String getItemType() {
        return BoosterItem.TYPE;
    }

    @Override
    protected long getCount() {
        return 1;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return gameObjectService.getDefinition(purchaseData.id())
                .filter(definition -> definition instanceof BoosterItemDefinition)
                .isPresent();
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        BoosterItem item = gameObjectService.create(purchaseData.id());
        item.setQuantity(new BigNumber(getTotalCount(purchaseData)));
        playerService.addItem(simulatorPlayer, item);
    }

}
