package dev.matswuuu.simulator.event.booster.handler;

import dev.matswuuu.simulator.event.booster.config.EffectBoosterRewardDefinition;
import dev.matswuuu.simulator.event.player.EventPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

import java.util.List;

public class EffectBoosterHandler implements BoosterHandler<EventPlayer, EffectBoosterRewardDefinition> {

    public static final String TYPE = "effect";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public void apply(EventPlayer eventPlayer, EffectBoosterRewardDefinition reward) {
        Player player = eventPlayer.getPlayer();
        player.addPotionEffect(reward.toPotionEffect());
    }

}
