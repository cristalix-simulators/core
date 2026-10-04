package dev.matswuuu.simulator.battlepass.tooltip;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.Reward;
import gg.cristalix.wada.common.menu.tooltip.Tooltip;

import java.util.ArrayList;
import java.util.List;

public class GameObjectTooltipProvider implements TooltipProvider<GameObjectReward> {

    private final GameObjectService gameObjectService;

    public GameObjectTooltipProvider(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    public Tooltip getTooltip(GameObjectReward reward) {
        GameObject gameObject = gameObjectService.create(reward.getName());

        List<String> description = new ArrayList<>(gameObject.getExtraDescription());
        description.add("\n");
        description.add(gameObject.getDescription());

        return Tooltip.builder()
                .title(gameObject.getDisplayName())
                .description(description)
                .build();
    }

}
