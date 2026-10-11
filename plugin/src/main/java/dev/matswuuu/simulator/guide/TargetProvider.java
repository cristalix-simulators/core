package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.requirement.config.LocationRequirement;
import org.bukkit.Location;

public interface TargetProvider<T extends LocationRequirement> {

    Location getTargetLocation(T requirement);

}
