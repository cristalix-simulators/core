package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.requirement.LocationRequirement;
import org.bukkit.Location;

public interface TargetProvider<T extends LocationRequirement> {

    Location getTargetLocation(T requirement);

}
