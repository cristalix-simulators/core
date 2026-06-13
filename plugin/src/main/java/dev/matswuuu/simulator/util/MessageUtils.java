package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.util.Vector;

@UtilityClass
public class MessageUtils {

    public int[] toArray(Block block) {
        return new int[]{block.getX(), block.getY(), block.getZ()};
    }

    public double[] toArray(Location location) {
        return new double[]{location.getX(), location.getY(), location.getZ()};
    }

    public double[] toArray(Vector vector) {
        return new double[]{vector.getX(), vector.getY(), vector.getZ()};
    }

}
