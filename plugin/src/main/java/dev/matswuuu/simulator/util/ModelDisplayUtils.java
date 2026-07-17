package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.visual.ModelDisplay;
import lombok.experimental.UtilityClass;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.Entity;
import ru.cristalix.core.model.BedrockModelParameters;

@UtilityClass
public class ModelDisplayUtils {

    public void applyModel(Entity entity, ModelDisplay modelDisplay) {
        var nmsEntity = ((CraftEntity) entity).getHandle();
        nmsEntity.updateCustomNBT(nbt -> {
            nbt.setString(BedrockModelParameters.MODEL_PATH_V2, modelDisplay.getPath());
            nbt.setString(BedrockModelParameters.TEXTURE, modelDisplay.getTexturePath());
            nbt.setString(BedrockModelParameters.ANIMATION, modelDisplay.getAnimation());
            return nbt;
        });
    }

}
