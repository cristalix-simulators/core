package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;

@SuppressWarnings({"rawtypes", "unchecked"})
public class GameObjectRewardHandler implements RewardHandler<
        SimulatorPlayer,
        GameObjectReward> {

    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService playerService;

    public GameObjectRewardHandler(GameObjectService gameObjectService,
                                   SimulatorPlayerService<?> playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    public void reward(SimulatorPlayer target,
                       GameObjectReward reward) {
        GameObject object = gameObjectService.create(reward.getName(), target);
        if (object instanceof CountableItem countableItem) {
            countableItem.setQuantity(reward.getQuantity());
        }
        playerService.addItem(target, object);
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

    @Override
    public BigNumber getQuantity(SimulatorPlayer target, GameObjectReward reward) {
        return reward.getQuantity();
    }

}
