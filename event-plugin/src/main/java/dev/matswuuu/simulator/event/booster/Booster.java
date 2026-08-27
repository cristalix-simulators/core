package dev.matswuuu.simulator.event.booster;

import dev.matswuuu.simulator.event.booster.config.BoosterRewardDefinition;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;

public record Booster(String id,
                      Location location,
                      ArmorStand entity,
                      BoosterRewardDefinition reward) {

    public void remove() {
        entity.remove();
    }

}
