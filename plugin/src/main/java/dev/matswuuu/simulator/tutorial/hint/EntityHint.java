package dev.matswuuu.simulator.tutorial.hint;

import gg.cristalix.wada.common.world.holder.MetadataHolder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Objects;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityHint extends Hint {

    public static final String TYPE = EntityHintData.TYPE;

    private String objectKey;
    private String metadataKey = "hint";
    private String metadataValue;

}
