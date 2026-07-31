package dev.matswuuu.simulator.lootbox.adapter;

import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceDefinition;
import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.UnboxResult;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.concurrent.CompletableFuture;

public class GameResourceCurrencyAdapter implements LootBoxCurrencyAdapter {

    private final GameResourceDefinition resourceDefinition;

    public GameResourceCurrencyAdapter(GameResourceDefinition resourceDefinition) {
        this.resourceDefinition = resourceDefinition;
    }

    @Override
    public String getCurrency() {
        return resourceDefinition.getName();
    }

    @Override
    public String getEmoji() {
        return resourceDefinition.getTextDisplay().getText();
    }

    @Override
    public CompletableFuture<BigNumber> getBalance(SimulatorPlayer simulatorPlayer) {
        GameResource resource = simulatorPlayer.requireResource(resourceDefinition.getName());
        return CompletableFuture.completedFuture(resource.getValue());
    }

    @Override
    public double getDiscount(SimulatorPlayer simulatorPlayer) {
        return 0;
    }

    @Override
    public CompletableFuture<UnboxResult> deduct(SimulatorPlayer simulatorPlayer,
                                                 LootBox lootBox,
                                                 int rollsCount) {
        double discount = getDiscount(simulatorPlayer);
        BigNumber price = lootBox.getPrice(rollsCount, discount);
        simulatorPlayer.subtractResource(resourceDefinition.getName(), price);
        return CompletableFuture.completedFuture(new UnboxResult(null));
    }

}
