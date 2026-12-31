package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.reward.GivenReward;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class GameObjectRewardHandler implements RewardHandler<
        SimulatorPlayer,
        GameObjectReward> {

    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService playerService;
    private final HudService hudService;

    public GameObjectRewardHandler(GameObjectService gameObjectService,
                                   SimulatorPlayerService<?> playerService,
                                   HudService hudService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.hudService = hudService;
    }

    @Override
    public @Nullable GivenReward reward(SimulatorPlayer target,
                                        GameObjectReward reward) {
        if (reward.getProbability() < 1 && ThreadLocalRandom.current().nextDouble() >= reward.getProbability()) {
            return null;
        }

        GameObject object = gameObjectService.create(reward.getName(), target);
        BigNumber amount = new BigNumber(1);
        if (object instanceof CountableItem countableItem) {
            BigNumber quantity = reward.isPercent() ? part(target, reward) : reward.getQuantity().random();
            if (!quantity.greaterThan(BigNumber.ZERO)) return null;
            countableItem.setQuantity(quantity);
            amount = quantity;
        }
        if (!playerService.addItem(target, object)) {
            return null;
        }

        hudService.showItemPickup(target, "reward:" + reward.getName(), object, amount);
        return new GivenReward(reward, amount);
    }

    @Override
    public RewardDescription getDescription(SimulatorPlayer target,
                                            GameObjectReward previousReward,
                                            GameObjectReward nextReward) {
        GameObject gameObject = gameObjectService.create(nextReward.getName());
        return RewardDescription.builder()
                .displayName(gameObject.getDisplayName())
                .description(gameObject.getDescription())
                .lore(gameObject.getExtraDescription())
                .build();
    }

    /**
     * @return the most the reward can give
     */
    @Override
    public BigNumber getQuantity(SimulatorPlayer target, GameObjectReward reward) {
        return reward.isPercent() ? part(target, reward) : reward.getQuantity().getMax();
    }

    /**
     * The part of the balance of the player that a percent reward gives, a whole number.
     */
    private BigNumber part(SimulatorPlayer target, GameObjectReward reward) {
        Optional<GameResource> balance = target.getResource(reward.getName());
        if (balance.isEmpty()) {
            return BigNumber.ZERO;
        }
        return balance.get().getValue().multiply(reward.getPercent() / 100).round();
    }

    /**
     * Copies the game object definition's display onto the reward, so the client can draw
     * it without an object lookup.
     *
     * <p>An explicitly configured display wins: only a reward with none gets the resolved
     * one, and the copy keeps later edits off the shared definition instance.
     */
    @Override
    public void enrich(GameObjectReward reward) {
        gameObjectService.getDefinition(reward.getName()).ifPresentOrElse(
                definition -> {
                    Display display = definition.getDisplay();
                    if (display != null) {
                        reward.setDisplay(display.copy());
                    }
                },
                () -> log.warn("No game object definition found for reward. name={}", reward.getName())
        );
    }

}
