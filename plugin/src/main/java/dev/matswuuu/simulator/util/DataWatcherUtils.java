package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Player;

@UtilityClass
public class DataWatcherUtils {

    public static <T> void update(Player player,
                                  DataWatcherObject<T> watcherObject,
                                  T value) {
        EntityPlayer nmsPlayer = ((CraftPlayer) player).getHandle();
        DataWatcher dataWatcher = nmsPlayer.getDataWatcher();

        if (!dataWatcher.d.containsKey(watcherObject.a())) {
            dataWatcher.register(watcherObject, value);
        } else {
            dataWatcher.set(watcherObject, value);
        }

        dataWatcher.markDirty(watcherObject);
    }

    public static <T> void update(DataWatcher dataWatcher,
                                  DataWatcherObject<T> watcherObject,
                                  T value) {
        DataWatcher.Item<T> item = dataWatcher.c(watcherObject);
        if (item == null) {
            dataWatcher.register(watcherObject, value);
            return;
        }
        item.a(value);
        dataWatcher.markDirty(watcherObject);
    }

}
