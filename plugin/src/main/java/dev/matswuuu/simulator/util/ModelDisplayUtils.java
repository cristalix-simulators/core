package dev.matswuuu.simulator.util;

import dev.matswuuu.fakeentity.entity.AbstractFakeEntity;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.experimental.UtilityClass;
import net.minecraft.server.v1_12_R1.DataWatcher;
import net.minecraft.server.v1_12_R1.DataWatcherObject;
import net.minecraft.server.v1_12_R1.NBTTagCompound;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import ru.cristalix.core.datasync.EntityDataParameters;
import ru.cristalix.core.datasync.EntityScaleData;
import ru.cristalix.core.model.BedrockModelParameters;
import ru.cristalix.core.util.UtilEntity;

@UtilityClass
public class ModelDisplayUtils {

    public void applyModel(Entity entity, EntityModelDisplay modelDisplay) {
        var nmsEntity = ((CraftEntity) entity).getHandle();
        applyModel(nmsEntity, modelDisplay);
    }

    public void applyModel(net.minecraft.server.v1_12_R1.Entity nmsEntity, EntityModelDisplay modelDisplay) {
        nmsEntity.updateCustomNBT(nbt -> writeModel(nbt, modelDisplay));
        if (nmsEntity.getBukkitEntity() instanceof LivingEntity livingEntity) {
            double scale = modelDisplay.getScale();
            if (scale != 1) {
                UtilEntity.setScale(livingEntity, scale, scale, scale);
            }
        }
    }

    /**
     * Applies the model to a fake entity. Call it before the entity spawns: the spawn packet carries
     * all of its metadata, while a scale changed afterwards reaches clients only with the entity's
     * next metadata update.
     */
    public void applyModel(AbstractFakeEntity fakeEntity, EntityModelDisplay modelDisplay) {
        fakeEntity.updateCustomNBT(nbt -> writeModel(nbt, modelDisplay));
        double scale = modelDisplay.getScale();
        if (scale != 1) {
            setFakeMetadata(fakeEntity.getDataWatcher(), EntityDataParameters.SCALE_DATA,
                    new EntityScaleData(scale, scale, scale));
        }
    }

    private NBTTagCompound writeModel(NBTTagCompound nbt, EntityModelDisplay modelDisplay) {
        if (StringUtils.isNotBlank(modelDisplay.getPath())) {
            nbt.setString(modelDisplay.getVersionNbt(), modelDisplay.getPath());
        }
        if (StringUtils.isNotBlank(modelDisplay.getTexturePath())) {
            nbt.setString(BedrockModelParameters.TEXTURE, modelDisplay.getTexturePath());
        }
        if (StringUtils.isNotBlank(modelDisplay.getAnimation())) {
            nbt.setString(BedrockModelParameters.ANIMATION, modelDisplay.getAnimation());
        }
        return nbt;
    }

    /**
     * Sets a value on a fake entity's data watcher. {@link DataWatcher#set} cannot be used: it
     * notifies the backing entity, which a fake entity's watcher does not have.
     */
    private <T> void setFakeMetadata(DataWatcher dataWatcher, DataWatcherObject<T> key, T value) {
        DataWatcher.Item<T> item = dataWatcher.c(key);
        if (item == null) {
            dataWatcher.register(key, value);
            return;
        }
        item.a(value);
        dataWatcher.markDirty(key);
    }

    public NBTTagCompound toNbt(ModelDisplay modelDisplay) {
        NBTTagCompound nbtTag = new NBTTagCompound();
        nbtTag.setString("path", modelDisplay.getPath());
        nbtTag.setString("texturePath", modelDisplay.getTexturePath());
        nbtTag.setString("animation", modelDisplay.getAnimation());
        return nbtTag;
    }

}
