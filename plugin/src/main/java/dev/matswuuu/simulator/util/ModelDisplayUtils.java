package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.experimental.UtilityClass;
import net.minecraft.server.v1_12_R1.NBTTagCompound;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import ru.cristalix.core.model.BedrockModelParameters;
import ru.cristalix.core.util.UtilEntity;

@UtilityClass
public class ModelDisplayUtils {

    public void applyModel(Entity entity, EntityModelDisplay modelDisplay) {
        var nmsEntity = ((CraftEntity) entity).getHandle();
        applyModel(nmsEntity, modelDisplay);
    }

    public void applyModel(net.minecraft.server.v1_12_R1.Entity nmsEntity, EntityModelDisplay modelDisplay) {
        nmsEntity.updateCustomNBT(nbt -> {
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
        });
        if (nmsEntity.getBukkitEntity() instanceof LivingEntity livingEntity) {
            double scale = modelDisplay.getScale();
            if (scale != 1) {
                UtilEntity.setScale(livingEntity, scale, scale, scale);
            }
        }
    }

    public NBTTagCompound toNbt(ModelDisplay modelDisplay) {
        NBTTagCompound nbtTag = new NBTTagCompound();
        nbtTag.setString("path", modelDisplay.getPath());
        nbtTag.setString("texturePath", modelDisplay.getTexturePath());
        nbtTag.setString("animation", modelDisplay.getAnimation());
        return nbtTag;
    }

}
