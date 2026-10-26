package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityHint extends WorldHint {

    public static final String TYPE = EntityHintData.TYPE;

    private String objectKey;
    private String metadataKey = "hint";
    private String metadataValue;

}
