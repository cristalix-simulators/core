package dev.matswuuu.simulator.tutorial.hint;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityHintData extends HintData {

    public static final String TYPE = "entity";

    private int entityId;

}
