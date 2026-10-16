package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.visual.beam.GuardianBeam;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplay;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Set;

record AwakeningSession(
        AwakeningTarget target,
        Set<GuardianBeam> beams,
        WorldDisplay lazer,
        List<BukkitTask> tasks,
        long endTime
) {

    boolean isActive() {
        return System.currentTimeMillis() < endTime;
    }

}
