package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityHintData extends WorldHintData {

    public static final String TYPE = "entity";

    private int entityId;

}
